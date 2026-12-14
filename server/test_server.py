import json, tempfile, unittest, threading
from pathlib import Path
from unittest.mock import patch
from urllib.request import urlopen, Request
from urllib.error import HTTPError
import server

class Tests(unittest.TestCase):
    def setUp(self):
        tmp=tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        server.FILE=Path(tmp.name)/"test.sqlite"
        server.init()
        http=server.ThreadingHTTPServer(("127.0.0.1",0),server.Handler)
        import secrets
        self.staff=secrets.token_urlsafe(24)
        http.staff={server.fingerprint(self.staff)}
        self.author=secrets.token_urlsafe(32)
        self.other=secrets.token_urlsafe(32)
        self.url="http://127.0.0.1:"+str(http.server_port)
        threading.Thread(target=http.serve_forever,daemon=True).start()
        self.addCleanup(http.server_close)
        self.addCleanup(http.shutdown)
    def get(self,path,body=None,key=None):
        req=Request(self.url+path,data=json.dumps(body).encode() if body else None,
                    headers={"Content-Type":"application/json"})
        if key:
            req.add_header("Authorization","Bearer "+key)
        with urlopen(req,timeout=4) as f:
            return json.load(f)
    def sample(self):
        return dict(name="Test",kind="coach",city="Алматы",lang="ҚАЗ",price="5000",note="Coach",contact="@example",lvl="8",
                    years="4",students="40",lessons="205",awards="Cup;League",schedule="19:00",focus="Demo",lineup="A;B",pool="Mirage",format="Online",level="5+",goalText="Cup")
    def test_media(self):
        import base64,zlib
        raw=zlib.decompress(base64.b64decode("eJz7f+P/AwYBLzdPNwZGRkaGBCBk+H+bwZmBmYkJhICABYhYOVhZWVhYudjZ2Th4uHh4uLm4uXn5hAR4+QT5uLkFxAQEhUVERUV5+MUlxEQkhERERUCGMDID9bCwcrKycorwcvOKkAz+H2AQ5GB0YHRgZlRiYBJkZBZk/H+EQZ6BgZGVEQwYoICRCehGNnYOTi5uoIKtAgxMjMzMTCzMIFcDZWuB8gwsgqxCioaObMKBiexKhSJGjRMXcig7bTwoGnTxg4pxUlETJ5eYuISklKqauoamlompmbmFpZWzi6ubu4enV3BIaFh4RGRUckpqWnpGZlZxSWlZeUVlVXNLa1t7R2fXpMlTpk6bPmPmrEWLlyxdtnzFylWbNm/Zum37jp27Dh0+cvTY8RMnT126fOXqtes3bt56+Ojxk6fPnr94+erjp89fvn77/uPnL5C/GBmYGWEAq78Egf5iYmFhZmEH+YuRqRykQJCFVdGQTcgxkD2xUFjJqJFDxGniwo0HOZWNgz6IJhVd5BJTMXmo+hHkNbDPiPNYE1k+g3sM4a9bDDzMjMDIYxZksGf4s2pRlwbDKB7Fo3gUj+JRTCJm/n8TAEVt1mc="))
        photo=base64.b64encode(raw).decode()
        for bad in ("invalid",photo[:-8],base64.b64encode(b"x"*200001).decode()):
            with self.assertRaises(HTTPError) as err:
                self.get("/submit/images",dict(self.sample(),photo=bad),self.author)
            self.assertEqual(err.exception.code,400)
        item=self.get("/submit/images",dict(self.sample(),photo=photo,logo=photo),self.author)["items"][0]
        url=self.url+"/media/"+item["body"]["photo"]
        def read(key):
            with urlopen(Request(url,headers={"Authorization":"Bearer "+key}),timeout=4) as f:
                return f.read()
        with self.assertRaises(HTTPError) as err:
            read(self.other)
        self.assertEqual(err.exception.code,404)
        for key in (self.author,self.staff):
            self.assertEqual(read(key),raw)
        response=self.get("/staff/decision",dict(id=item["id"],decision="approved"),self.staff)
        self.assertEqual(response["archive"][0]["status"],"approved")
        self.assertEqual(read(self.other),raw)
        self.assertEqual(self.get("/list")["items"][0]["photo"],item["body"]["photo"])

    def test_directory(self):
        item=self.sample()
        self.get("/submit",dict(item,approved=True,role="admin"),self.author)
        self.assertEqual(self.get("/list")["items"],[])
        self.assertEqual(self.get("/mine",key=self.other)["items"],[])
        queue=self.get("/staff/queue",key=self.staff)["items"]
        self.assertEqual(queue[0]["body"],item)
        decision=dict(id=queue[0]["id"],decision="approved")
        for key in [None,self.author,self.other]:
            for path,body in [("/staff/queue",None),("/staff/decision",decision)]:
                with self.assertRaises(HTTPError) as err:
                    self.get(path,body,key)
                self.assertEqual(err.exception.code,403)
        self.assertEqual(self.get("/list")["items"],[])
        self.get("/staff/decision",decision,self.staff)
        self.assertEqual(self.get("/list")["items"],[item])
        self.assertEqual(self.get("/mine",key=self.author)["items"][0]["status"],"approved")
        with self.assertRaises(HTTPError) as err:
            self.get("/staff/decision",decision,self.staff)
        self.assertEqual(err.exception.code,409)
    def test_team_rejection(self):
        team=dict(self.sample(),kind="team",slots="3",matches="10",wins="11")
        with self.assertRaises(HTTPError) as err:
            self.get("/submit",team,self.author)
        self.assertEqual(err.exception.code,400)
        team["wins"]="6"
        item=self.get("/submit",team,self.author)["items"][0]
        self.assertEqual(item["status"],"pending")
        choice=dict(id=item["id"],decision="rejected",reason="Check your contact")
        self.get("/staff/decision",choice,self.staff)
        own=self.get("/mine",key=self.author)["items"][0]
        self.assertEqual(own["reason"],choice["reason"])
        self.assertEqual(own["status"],"rejected")
        self.assertEqual(self.get("/list")["items"],[])
        team["contact"]="@example2"
        self.assertEqual(self.get("/submit",team,self.author)["items"][0]["status"],"pending")
    def test_migration(self):
        server.database("DROP TABLE listings")
        server.database("CREATE TABLE listings(id INTEGER PRIMARY KEY,body TEXT UNIQUE,approved INTEGER DEFAULT 0)")
        server.database("INSERT INTO listings(body,approved) VALUES (?,1)",(json.dumps(self.sample()),))
        server.init()
        self.assertEqual(server.public(),[self.sample()])
    def test_connect(self):
        from urllib.parse import urlsplit,parse_qs
        import connect
        env=dict(FACEIT_CLIENT_ID="test",FACEIT_CLIENT_SECRET="example",
                 FACEIT_REDIRECT_URI="https://example.org/oauth/callback")
        with patch.dict("os.environ",env):
            proof="test-proof"
            request=parse_qs(urlsplit(connect.start(connect.digest(proof))).query)
            self.assertEqual(request["code_challenge_method"],["S256"])
            state=request["state"][0]
            with patch.object(connect,"request_json",side_effect=[{"access_token":"test"},{"sub":"42","nickname":"Demo"}]):
                ticket=connect.callback(state,"example-code")
            data=self.get("/oauth/redeem",dict(ticket=ticket,proof=proof))
            self.assertEqual(data,{"sub":"42","name":"Demo"})
            with self.assertRaises(HTTPError):
                self.get("/oauth/redeem",dict(ticket=ticket,proof=proof))
            with self.assertRaises(KeyError):
                connect.callback(state,"example-code")
            with self.assertRaises(ValueError):
                connect.redeem(connect.store(connect.tickets,(connect.digest(proof),data),120),"wrong")
    def test_face(self):
        p=dict(player_id="x",nickname="Test",games=dict(cs2=dict(skill_level=8,faceit_elo=1642)))
        stats={"Final Score":"13 / 9","Match Finished At":"1770000000000","Map":"de_dust2","Kills":"15","Deaths":"14","Assists":"2","Headshots":"7"}
        items=[dict(stats=dict(stats,Result=str(j))) for j in (0,1)]
        with patch.object(server,"api",side_effect=[p,dict(items=items)]):
            rows=self.get("/face?nick=Test")["rows"]
            self.assertEqual([r["us"] for r in rows],[9,13])
            self.assertEqual(rows[0]["map"],"Dust II")
if __name__=="__main__":
    unittest.main()
