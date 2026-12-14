"""FACEIT Connect. Run a single server process behind HTTPS."""
import base64
import hashlib
import json
import os
import re
import secrets
import threading
import time
from urllib.parse import urlencode
from urllib.request import Request, urlopen

AUTH="https://accounts.faceit.com"
TOKEN="https://api.faceit.com/auth/v1/oauth/token"
USER="https://api.faceit.com/auth/v1/resources/userinfo"
lock=threading.Lock()
pending={}
tickets={}

def encode(b):
    return base64.urlsafe_b64encode(b).decode().rstrip("=")

def digest(text):
    return encode(hashlib.sha256(text.encode()).digest())

def config():
    client=os.environ["FACEIT_CLIENT_ID"]
    secret=os.environ["FACEIT_CLIENT_SECRET"]
    redirect=os.environ["FACEIT_REDIRECT_URI"]
    if not client or not secret or not re.fullmatch(r"https://[A-Za-z0-9.:-]+/oauth/callback",redirect):
        raise ValueError()
    return client,secret,redirect

def store(table,value,ttl):
    with lock:
        now=time.monotonic()
        for key in list(table):
            if table[key][0]<now:
                del table[key]
        if len(table)>=1000:
            raise ValueError()
        key=secrets.token_urlsafe(24)
        table[key]=(now+ttl,value)
        return key

def take(table,key):
    with lock:
        expires,value=table.pop(key)
    if expires<time.monotonic():
        raise ValueError()
    return value

def start(challenge):
    client,_,redirect=config()
    if not re.fullmatch("[a-zA-Z0-9_-]{43}",challenge):
        raise ValueError()
    verifier=secrets.token_urlsafe(48)
    state=store(pending,(verifier,challenge),600)
    return AUTH+"?"+urlencode(dict(client_id=client,redirect_uri=redirect,
        response_type="code",scope="openid profile",state=state,
        code_challenge=digest(verifier),code_challenge_method="S256"))

def request_json(req):
    with urlopen(req,timeout=10) as response:
        return json.load(response)

def callback(state,code):
    client,secret,redirect=config()
    verifier,challenge=take(pending,state)
    basic=base64.b64encode((client+":"+secret).encode()).decode()
    payload=urlencode(dict(grant_type="authorization_code",code=code,
                          redirect_uri=redirect,code_verifier=verifier)).encode()
    response=request_json(Request(TOKEN,data=payload,headers={
        "Authorization":"Basic "+basic,"Content-Type":"application/x-www-form-urlencoded"}))
    user=request_json(Request(USER,headers={"Authorization":"Bearer "+response["access_token"]}))
    uid=user.get("sub") or user.get("guid")
    if not isinstance(uid,str) or not uid:
        raise ValueError()
    name=user.get("nickname") or user.get("preferred_username") or "FACEIT"
    return store(tickets,(challenge,dict(sub=uid,name=name)),120)

def redeem(ticket,proof):
    challenge,user=take(tickets,ticket)
    if not secrets.compare_digest(challenge,digest(proof)):
        raise ValueError()
    return user
