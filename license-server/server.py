"""Standalone Android checkout only. No Telegram bot checkout or wallet keys."""
import os, time, sqlite3, secrets, hashlib, re, base64, hmac, asyncio, logging
from contextlib import asynccontextmanager
from contextlib import contextmanager
from pathlib import Path
import httpx
from fastapi import FastAPI, HTTPException, Header
from pydantic import BaseModel, Field
from cryptography.hazmat.primitives import serialization, hashes
from cryptography.hazmat.primitives.asymmetric import padding, rsa
from payment import WALLET, PRICE, matches, tx_hash

DB = os.environ.get("AMEN_LICENSE_DB", "licenses.sqlite3")
key = serialization.load_pem_private_key(Path(os.environ["AMEN_LICENSE_PRIVATE_KEY"]).read_bytes(), password=None)
if not isinstance(key, rsa.RSAPrivateKey) or key.key_size < 2048:
    raise RuntimeError("RSA signing key required")
SALES_ENABLED = os.environ.get("AMEN_ROOT_SALES_ENABLED", "0") == "1"
def require_sales():
    if not SALES_ENABLED: raise HTTPException(503, "Root PRO activation paused")
OWNER_HASH = os.environ.get("AMEN_OWNER_CODE_SHA256", "")
if OWNER_HASH and not re.fullmatch(r"[a-f0-9]{64}", OWNER_HASH):
    raise RuntimeError("Invalid owner code hash")
log = logging.getLogger("amen.payments")
@asynccontextmanager
async def lifespan(app):
    worker = asyncio.create_task(payment_worker()) if SALES_ENABLED else None
    try:
        yield
    finally:
        if worker is not None:
            worker.cancel()
            try: await worker
            except asyncio.CancelledError: pass
app = FastAPI(docs_url=None, redoc_url=None, openapi_url=None, lifespan=lifespan)
def sha(s): return hashlib.sha256(s.encode()).hexdigest()
@contextmanager
def db():
    c = sqlite3.connect(DB, timeout=10)
    c.row_factory = sqlite3.Row
    try:
        with c: yield c
    finally: c.close()
with db() as c:
    c.executescript("""
    CREATE TABLE IF NOT EXISTS licenses (install TEXT PRIMARY KEY, kind TEXT NOT NULL, tx TEXT UNIQUE, created INTEGER NOT NULL);
    CREATE TABLE IF NOT EXISTS invoices (id TEXT PRIMARY KEY, install TEXT NOT NULL, created INTEGER NOT NULL, expires INTEGER NOT NULL);
    CREATE INDEX IF NOT EXISTS inv_install ON invoices(install,created);
    CREATE TABLE IF NOT EXISTS owner_codes (digest TEXT PRIMARY KEY);
    """)
def auth(value):
    if not value or not re.fullmatch(r"Bearer [a-f0-9]{64}", value):
        raise HTTPException(401, "Invalid install credential")
    return sha(value[7:])
def credit(invoice, tx, now):
    requested = tx_hash(tx.get("hash"))
    if not requested or not matches(tx, invoice, requested, now):
        return False
    try:
        with db() as c:
            c.execute("BEGIN IMMEDIATE")
            if c.execute("SELECT 1 FROM licenses WHERE install=?", (invoice["install"],)).fetchone():
                return False
            c.execute("INSERT INTO licenses VALUES(?,?,?,?)",(invoice["install"],"paid",requested,now))
        return True
    except sqlite3.IntegrityError:
        return False

def scan_payments():
    now = int(time.time())
    # Include invoices paid before expiration even if the indexer was unavailable.
    # Automatic recovery window: seven days after expiry. Older payments use manual review.
    with db() as c:
        pending = {row["id"]:dict(row) for row in c.execute(
            "SELECT i.* FROM invoices i LEFT JOIN licenses l ON i.install=l.install WHERE l.install IS NULL AND i.expires>=?",
            (now-7*86400,))}
    if not pending: return
    headers = {}
    if os.environ.get("TONCENTER_API_KEY"): headers["X-API-Key"] = os.environ["TONCENTER_API_KEY"]
    params = {"account":WALLET,"start_utime":min(i["created"] for i in pending.values()),"end_utime":now-60,"sort":"asc","limit":1000}
    if params["start_utime"]>params["end_utime"]: return
    last_lt = -1
    with httpx.Client(timeout=15,headers=headers) as client:
        for page in range(20):
            if last_lt>=0: params["start_lt"]=str(last_lt+1)
            res=client.get("https://toncenter.com/api/v3/transactions",params=params)
            res.raise_for_status()
            txs=res.json()["transactions"]
            if not isinstance(txs,list): raise ValueError("Invalid index response")
            for tx in txs:
                lt=int(tx["lt"])
                if lt<=last_lt: raise ValueError("Non-monotonic transaction order")
                last_lt=lt
                comment=((tx.get("in_msg") or {}).get("message_content") or {}).get("decoded") or {}
                if not isinstance(comment,dict): continue
                invoice=pending.get(comment.get("comment")) if isinstance(comment.get("comment"),str) else None
                if invoice and credit(invoice,tx,now): pending.pop(invoice["id"],None)
            if len(txs)<1000 or not pending: return
            time.sleep(1.1)
        log.warning("Payment scan reached page limit; operator review required")

async def payment_worker():
    while True:
        try:
            await asyncio.to_thread(scan_payments)
        except Exception as exc:
            log.warning("Payment scan unavailable: %s", type(exc).__name__)
        await asyncio.sleep(20)

class Challenge(BaseModel):
    nonce: str = Field(pattern=r"^[a-f0-9]{64}$")
class Claim(BaseModel):
    code: str = Field(min_length=32, max_length=128)
class Verify(BaseModel):
    invoice: str = Field(pattern=r"^AMEN-[a-f0-9]{32}$")
    tx: str = Field(min_length=40, max_length=100)
@app.post("/v1/status")
def status(body: Challenge, authorization: str = Header(default="")):
    install = auth(authorization)
    with db() as c: row = c.execute("SELECT kind FROM licenses WHERE install=?", (install,)).fetchone()
    kind = row["kind"] if row else "none"
    expires = int(time.time()) + 300
    payload = f"AMEN-ROOT-V1|{install}|{body.nonce}|{kind}|{expires}"
    sig = key.sign(payload.encode(), padding.PKCS1v15(), hashes.SHA256())
    return {"payload": payload, "signature": base64.b64encode(sig).decode()}
@app.post("/v1/invoice")
def invoice(authorization: str = Header(default="")):
    require_sales()
    install = auth(authorization); now = int(time.time())
    with db() as c:
        c.execute("BEGIN IMMEDIATE")
        if c.execute("SELECT 1 FROM licenses WHERE install=?", (install,)).fetchone():
            raise HTTPException(409, "Already licensed")
        row = c.execute("SELECT * FROM invoices WHERE install=? AND expires>? ORDER BY created DESC LIMIT 1",(install,now)).fetchone()
        if not row:
            id = "AMEN-" + secrets.token_hex(16)
            c.execute("INSERT INTO invoices VALUES(?,?,?,?)",(id,install,now,now+86400))
            row = c.execute("SELECT * FROM invoices WHERE id=?",(id,)).fetchone()
    return {"invoice":row["id"],"wallet":WALLET,"amount_nano":PRICE,"expires":row["expires"]}
@app.post("/v1/current_invoice")
def current_invoice(authorization: str = Header(default="")):
    require_sales()
    install = auth(authorization)
    with db() as c:
        row = c.execute("SELECT * FROM invoices WHERE install=? AND expires>? ORDER BY created DESC LIMIT 1",(install,int(time.time()))).fetchone()
    if not row: return {"invoice":None}
    return {"invoice":row["id"],"wallet":WALLET,"amount_nano":PRICE,"expires":row["expires"]}

@app.post("/v1/verify")
def verify(body: Verify, authorization: str = Header(default="")):
    require_sales()
    install = auth(authorization); requested = tx_hash(body.tx)
    if not requested: raise HTTPException(400,"Invalid transaction hash")
    with db() as c:
        row = c.execute("SELECT * FROM invoices WHERE id=? AND install=?",(body.invoice,install)).fetchone()
        if not row: raise HTTPException(404,"Invoice not found")
        invoice = dict(row)
        old = c.execute("SELECT kind FROM licenses WHERE install=?",(install,)).fetchone()
        if old: return {"result":"already_licensed"}
    headers = {}
    if os.environ.get("TONCENTER_API_KEY"): headers["X-API-Key"] = os.environ["TONCENTER_API_KEY"]
    try:
        res = httpx.get("https://toncenter.com/api/v3/transactions",params={"account":WALLET,"hash":requested,"limit":2},headers=headers,timeout=15)
        res.raise_for_status()
        transactions = res.json()["transactions"]
    except (httpx.HTTPError, ValueError, KeyError):
        raise HTTPException(503,"Blockchain verification unavailable")
    if not isinstance(transactions,list) or len(transactions)!=1 or not matches(transactions[0],invoice,requested,int(time.time())):
        raise HTTPException(409,"No matching confirmed payment; check comment, amount and transaction hash")
    if not credit(invoice, transactions[0], int(time.time())):
        with db() as c:
            if c.execute("SELECT 1 FROM licenses WHERE install=?",(install,)).fetchone(): return {"result":"already_licensed"}
        raise HTTPException(409,"Transaction already used")
    return {"result":"confirmed"}
@app.post("/v1/owner")
def owner(body: Claim, authorization: str = Header(default="")):
    require_sales()
    install = auth(authorization)
    if not OWNER_HASH or not hmac.compare_digest(sha(body.code),OWNER_HASH):
        raise HTTPException(403,"Invalid owner activation")
    try:
        with db() as c:
            c.execute("BEGIN IMMEDIATE")
            c.execute("INSERT INTO owner_codes VALUES(?)",(OWNER_HASH,))
            c.execute("INSERT INTO licenses VALUES(?,?,?,?)",(install,"owner",None,int(time.time())))
    except sqlite3.IntegrityError:
        raise HTTPException(409,"Code already used or installation licensed")
    return {"result":"confirmed"}
