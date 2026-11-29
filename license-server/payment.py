import base64
import binascii
import re

WALLET = "UQDfPEJUhKiUbAcbsuy-PpHwZgDRbd-3CEhW6JOC8cCQX5DV"
PRICE = 10_000_000_000

def raw_address(value):
    if not isinstance(value, str):
        return None
    if re.fullmatch(r"0:[0-9a-fA-F]{64}", value):
        return value.lower()
    try:
        b = base64.b64decode(value, altchars=b"-_", validate=True)
        if len(b) != 36 or b[0] not in (0x11, 0x51) or b[1] != 0:
            return None
        if binascii.crc_hqx(b[:-2], 0) != int.from_bytes(b[-2:], "big"):
            return None
        return "0:" + b[2:34].hex()
    except (ValueError, binascii.Error):
        return None

def tx_hash(value):
    if not isinstance(value, str):
        return None
    if re.fullmatch(r"[0-9a-fA-F]{64}", value):
        return value.lower()
    try:
        data = base64.b64decode(value, altchars=b"-_", validate=True)
        return data.hex() if len(data) == 32 else None
    except (ValueError, binascii.Error):
        return None

def matches(tx, invoice, requested_hash, now):
    """Fail closed on missing or ambiguous provider fields. No client-provided amount/recipient."""
    if raw_address(WALLET) is None:
        return False
    try:
        msg = tx["in_msg"]
        decoded = msg["message_content"]["decoded"]
        return (
            tx_hash(tx["hash"]) == requested_hash
            and raw_address(tx["account"]) == raw_address(WALLET)
            and raw_address(msg["destination"]) == raw_address(WALLET)
            and raw_address(msg["source"]) is not None
            and raw_address(msg["source"]) != raw_address(WALLET)
            and tx["description"]["aborted"] is False
            and tx.get("emulated", False) is False
            and msg["bounced"] is False
            and msg.get("opcode") in (0, "0", "0x00000000")
            and not msg.get("value_extra_currencies")
            and int(msg["value"]) == PRICE
            and decoded.get("type") == "text_comment"
            and decoded.get("comment") == invoice["id"]
            and invoice["created"] <= int(tx["now"]) <= invoice["expires"]
            and int(tx["now"]) <= now - 60
            and int(tx["mc_block_seqno"]) > 0
        )
    except (KeyError, ValueError, TypeError, AttributeError):
        return False
