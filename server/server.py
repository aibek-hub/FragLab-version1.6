"""Local FragLab gateway. Public serving requires an HTTPS reverse proxy."""
import base64
import os, json, re, sqlite3, sys, hashlib, secrets
from urllib.parse import urlencode, urlsplit, parse_qs, quote
from urllib.request import Request, urlopen
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from datetime import datetime, timezone, timedelta
from pathlib import Path
from contextlib import closing

FILE = Path(__file__).with_name("community.sqlite")
KZ = timezone(timedelta(hours=5))

def api(path):
    token = os.environ.get("FACEIT_API_KEY")
    if not token:
        raise RuntimeError("Missing FACEIT_API_KEY")
    req = Request("https://open.faceit.com/data/v4/"+path,
                  headers={"Authorization":"Bearer "+token, "Accept":"application/json"})
    with urlopen(req, timeout=6) as f:
        return json.load(f)

def normalize(s):
    score = [int(i) for i in re.findall(r"\d+", str(s["Final Score"]))]
    if len(score)!=2:
        raise ValueError("score")
    score.sort(reverse=str(s["Result"])=="1")
    ts = int(s.get("Match Finished At") or s.get("Match Created At") or s["Created At"])
    if ts>10**11:
        ts/=1000
    name = s["Map"].removeprefix("de_")
    return dict(map="Dust II" if name.lower()=="dust2" else name.title(),
                date=str(datetime.fromtimestamp(ts,KZ).date()),us=score[0],them=score[1],
                k=int(s["Kills"]),d=int(s["Deaths"]),a=int(s["Assists"]),hs=int(s["Headshots"]))

def face(nick):
    p=api("players?"+urlencode(dict(nickname=nick,game="cs2")))
    g=p["games"]["cs2"]
    items=api("players/"+quote(p["player_id"],safe="")+"/games/cs2/stats?limit=50")["items"]
    rows=[]
    for item in items:
        try:
            rows.append(normalize(item["stats"]))
        except (ValueError,TypeError,KeyError):
            continue
    if items and not rows:
        raise ValueError("Missing statistics")
    return dict(name=p["nickname"],level=g["skill_level"],elo=g["faceit_elo"],rows=rows)

def database(sql,args=()):
    with closing(sqlite3.connect(FILE)) as db, db:
        return db.execute(sql,args).fetchall()

def init():
    database("CREATE TABLE IF NOT EXISTS listings(id INTEGER PRIMARY KEY, body TEXT UNIQUE, approved INTEGER DEFAULT 0)")
    with closing(sqlite3.connect(FILE)) as db,db:
        db.execute("CREATE TABLE IF NOT EXISTS artwork(digest TEXT PRIMARY KEY, content BLOB NOT NULL)")
        db.execute("CREATE TABLE IF NOT EXISTS attachments(listing INTEGER, digest TEXT, PRIMARY KEY(listing,digest))")
        db.execute("CREATE INDEX IF NOT EXISTS by_digest ON attachments(digest)")
        db.execute("CREATE TRIGGER IF NOT EXISTS clean_art AFTER DELETE ON listings BEGIN DELETE FROM attachments WHERE listing=OLD.id; DELETE FROM artwork WHERE digest NOT IN (SELECT digest FROM attachments); END")
        cols={r[1] for r in db.execute("PRAGMA table_info(listings)")}
        for col in ("owner","reason","reviewer","created","reviewed"):
            if col not in cols:
                db.execute("ALTER TABLE listings ADD COLUMN "+col+" TEXT NOT NULL DEFAULT ''")
        db.execute("CREATE INDEX IF NOT EXISTS by_owner ON listings(owner,id)")
        db.execute("CREATE INDEX IF NOT EXISTS by_state ON listings(approved,id)")

def now():
    return datetime.now(KZ).strftime("%Y-%m-%d %H:%M")

def public():
    return [json.loads(x[0]) for x in database("SELECT body FROM listings WHERE approved=1 ORDER BY id DESC LIMIT 250")]

def entries(owner=None,archive=False):
    where,args=("approved=0",()) if owner is None else ("owner=?",(owner,))
    if archive:
        where,args="approved<>0",()
    rows=database("SELECT id,body,approved,reason,created,reviewed FROM listings WHERE "+where+" ORDER BY id DESC LIMIT 250",args)
    return [dict(id=i,body=json.loads(data),status={0:"pending",1:"approved",-1:"rejected"}[status],
                 reason=reason,created=created,reviewed=reviewed) for i,data,status,reason,created,reviewed in rows]

def fingerprint(key):
    return hashlib.sha256(key.encode()).hexdigest()

def image_data(value,wide):
    if not isinstance(value,str) or len(value)>266668:
        raise ValueError()
    raw=base64.b64decode(value,validate=True)
    if len(raw)>200000 or not raw.startswith(b"\xff\xd8") or not raw.endswith(b"\xff\xd9"):
        raise ValueError()
    pos=2
    found=False
    while pos+4<len(raw) and raw[pos]==255:
        marker=raw[pos+1]
        size=int.from_bytes(raw[pos+2:pos+4],"big")
        if size<2 or pos+size+2>=len(raw):
            raise ValueError()
        if marker==0xc0:
            if found or size<11 or raw[pos+4]!=8:
                raise ValueError()
            dims=tuple(int.from_bytes(raw[j:j+2],"big") for j in (pos+5,pos+7))
            if dims!=((360,900) if wide else (320,320)):
                raise ValueError()
            found=True
        elif marker==0xda and found:
            return raw
        elif marker==0xe2:
            if size>4096 or not raw.startswith(b"ICC_PROFILE\x00",pos+4):
                raise ValueError()
        elif marker not in (0xe0,0xdb,0xc4,0xdd):
            raise ValueError()
        pos+=2+size
    raise ValueError()

def submit(owner,body,images=None):
    assets={}
    if images:
        obj=json.loads(body)
        for field in ("photo","logo","banner"):
            if field in images:
                raw=image_data(images[field],field=="banner")
                digest=hashlib.sha256(raw).hexdigest()
                assets[digest]=raw
                obj[field]=digest
        if not assets:
            raise ValueError()
        body=json.dumps(obj,ensure_ascii=False)
    with closing(sqlite3.connect(FILE)) as db,db:
        db.execute("BEGIN IMMEDIATE")
        existing=db.execute("SELECT owner,approved FROM listings WHERE body=?",(body,)).fetchone()
        if existing:
            return existing==(owner,0)
        i=db.execute("INSERT INTO listings(body,owner,created) VALUES(?,?,?)",(body,owner,now())).lastrowid
        for digest,raw in assets.items():
            db.execute("INSERT OR IGNORE INTO artwork VALUES(?,?)",(digest,raw))
            db.execute("INSERT INTO attachments VALUES(?,?)",(i,digest))
        return True

def decide(data,reviewer):
    i=data.get("id")
    status=data.get("decision")
    reason=data.get("reason","")
    if type(i) is not int or not 1<=i<=2**63-1 or status not in ("approved","rejected"):
        raise ValueError()
    if not isinstance(reason,str) or len(reason)>220 or (status=="rejected" and not reason.strip()):
        raise ValueError()
    with closing(sqlite3.connect(FILE)) as db,db:
        change=db.execute("UPDATE listings SET approved=?,reason=?,reviewer=?,reviewed=? WHERE id=? AND approved=0",
            (1 if status=="approved" else -1,reason.strip(),reviewer,now(),i))
        return change.rowcount==1

def validate(obj):
    if not isinstance(obj,dict) or obj.get("kind") not in ("team","coach"):
        raise ValueError()
    fee="price" if obj["kind"]=="coach" else "slots"
    stats=["students","lessons"] if fee=="price" else ["matches","wins"]
    fields=["kind","name","city","lang","lvl","contact","note",fee,"years","awards"]+stats
    if any(not isinstance(obj.get(k),str) or len(obj[k])>220 or not obj[k].strip() and k!="awards" for k in fields):
        raise ValueError()
    if not re.fullmatch("@?[A-Za-z0-9_]{5,32}",obj["contact"]) or not 1<=int(obj["lvl"])<=10:
        raise ValueError()
    if not (0<=int(obj[fee])<=1000000 if fee=="price" else 1<=int(obj[fee])<=5):
        raise ValueError()
    if not 0<=int(obj["years"])<=60 or any(not 0<=int(obj[k])<=1000000 for k in stats):
        raise ValueError()
    if fee=="slots" and int(obj["wins"])>int(obj["matches"]):
        raise ValueError()
    for key in ("schedule","format","focus","level","pool","lineup","goalText"):
        if key in obj:
            if not isinstance(obj[key],str) or len(obj[key])>220:
                raise ValueError()
            fields.append(key)
    return json.dumps({k:obj[k].strip() for k in fields},ensure_ascii=False)

import connect

class Handler(BaseHTTPRequestHandler):
    def log_request(self,code="-",size="-"):
        # The callback URL contains a short-lived authorization code.
        self.log_message("%s %s %s",self.command,urlsplit(self.path).path,code)
    def end_headers(self):
        self.send_header("Cache-Control","no-store")
        self.send_header("Referrer-Policy","no-referrer")
        super().end_headers()
    def oauth(self,url):
        q=parse_qs(url.query)
        try:
            if url.path=="/oauth/start":
                location=connect.start(q["challenge"][0])
                self.send_response(302)
                self.send_header("Location",location)
                self.end_headers()
                return
            ticket=connect.callback(q["state"][0],q["code"][0])
        except Exception:
            return self.reply({"error":"FACEIT Connect unavailable or cancelled"},400)
        body=("FragLab / FACEIT · Код для входа / Кіру коды (120 с)\n\n"+ticket+
              "\n\nВведите код только в приложении FragLab. Никому не передавайте его.").encode()
        self.send_response(200)
        self.send_header("Content-Type","text/plain; charset=utf-8")
        self.send_header("Content-Length",str(len(body)))
        self.end_headers()
        self.wfile.write(body)
    def reply(self,value,status=200):
        b=json.dumps(value,ensure_ascii=False).encode()
        self.send_response(status)
        self.send_header("Content-Type","application/json; charset=utf-8")
        self.send_header("Content-Length",str(len(b)))
        self.end_headers()
        self.wfile.write(b)
    def bearer(self):
        m=re.fullmatch(r"Bearer ([A-Za-z0-9_-]{20,128})",self.headers.get("Authorization",""))
        return m.group(1) if m else ""
    def staff(self):
        token=self.bearer()
        return bool(token and any(secrets.compare_digest(fingerprint(token),k) for k in getattr(self.server,"staff",())))
    def do_GET(self):
        url=urlsplit(self.path)
        if url.path in ("/oauth/start","/oauth/callback"):
            return self.oauth(url)
        if url.path=="/list":
            self.reply(dict(items=public(),media=True))
        elif re.fullmatch("/media/[0-9a-f]{64}",url.path):
            rows=database("""SELECT content FROM artwork JOIN attachments USING(digest)
                JOIN listings ON listings.id=attachments.listing
                WHERE digest=? AND (approved=1 OR owner=? OR ?) LIMIT 1""",
                (url.path.split("/")[-1],fingerprint(self.bearer()),self.staff()))
            if not rows:
                return self.reply({},404)
            raw=rows[0][0]
            self.send_response(200)
            self.send_header("Content-Type","image/jpeg")
            self.send_header("X-Content-Type-Options","nosniff")
            self.send_header("Content-Length",str(len(raw)))
            self.end_headers()
            self.wfile.write(raw)
        elif url.path=="/staff/queue":
            if not self.staff():
                return self.reply({},403)
            self.reply(dict(items=entries(),archive=entries(archive=True)))
        elif url.path=="/mine":
            if not self.bearer():
                return self.reply({},403)
            self.reply(dict(items=entries(fingerprint(self.bearer()))))
        elif url.path=="/face":
            try:
                nick=parse_qs(url.query)["nick"][0]
                if not re.fullmatch(r"[\w-]{1,32}",nick):
                    raise ValueError()
                self.reply(face(nick))
            except Exception:
                self.reply({"error":"FACEIT unavailable"},502)
        else:
            self.reply({},404)
    def do_POST(self):
        if self.path=="/oauth/redeem":
            try:
                size=int(self.headers.get("Content-Length","0"))
                if not 1<=size<=1024:
                    raise ValueError()
                body=json.loads(self.rfile.read(size))
                return self.reply(connect.redeem(body["ticket"],body["proof"]))
            except Exception:
                return self.reply({"error":"Invalid or expired code"},400)
        if self.path not in ("/submit","/submit/images","/staff/decision"):
            return self.reply({},404)
        if not self.bearer() or (self.path=="/staff/decision" and not self.staff()):
            return self.reply({},403)
        try:
            n=int(self.headers.get("Content-Length","0"))
            if not 1<=n<=(950000 if self.path=="/submit/images" else 24000) or self.headers.get_content_type()!="application/json":
                raise ValueError()
            data=json.loads(self.rfile.read(n))
            if not isinstance(data,dict):
                raise ValueError()
            who=fingerprint(self.bearer())
            if self.path in ("/submit","/submit/images"):
                if not submit(who,validate(data),data if self.path=="/submit/images" else None):
                    return self.reply({},409)
                return self.reply(dict(items=entries(who)))
            if not decide(data,who):
                return self.reply({},409)
            self.reply(dict(items=entries(),archive=entries(archive=True),public=public()))
        except (ValueError,TypeError,KeyError):
            self.reply({},400)

if __name__=="__main__":
    init()
    if len(sys.argv)==1:
        http=ThreadingHTTPServer(("127.0.0.1",8080),Handler)
        keys=os.environ.get("FRAGLAB_STAFF_KEYS","").split()
        if not keys:
            keys=[secrets.token_urlsafe(18)]
            if sys.stdout.isatty():
                print("FragLab | Staff key for this session:",keys[0])
        if any(not re.fullmatch("[A-Za-z0-9_-]{20,128}",k) for k in keys):
            raise SystemExit("Use random staff keys of 20-128 URL-safe characters")
        http.staff={fingerprint(k) for k in keys}
        del keys
        print("FragLab | 127.0.0.1:8080 | Stop: Ctrl+C",flush=True)
        http.serve_forever()
    elif sys.argv[1]=="list":
        for row in database("SELECT id,approved,created,reviewed FROM listings"):
            print(*row)
    elif sys.argv[1]=="remove":
        database("DELETE FROM listings WHERE id=?",(int(sys.argv[2]),))
