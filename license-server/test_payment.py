import unittest
from payment import WALLET,PRICE,raw_address,matches
class PaymentTest(unittest.TestCase):
    def test_payment(self):
        invoice={"id":"AMEN-123","created":100,"expires":300}
        h="ab"*32
        tx={"hash":h,"account":WALLET,"description":{"aborted":False},"now":200,"mc_block_seqno":123,"in_msg":{"source":"0:"+"11"*32,"destination":WALLET,"bounced":False,"opcode":0,"value":str(PRICE),"message_content":{"decoded":{"type":"text_comment","comment":invoice["id"]}}}}
        self.assertIsNotNone(raw_address(WALLET))
        self.assertTrue(matches(tx,invoice,h,261))
        self.assertFalse(matches(tx,invoice,h,250))
        self.assertFalse(matches(tx,invoice,"cd"*32,261))
        tx["in_msg"]["value"]="1"
        self.assertFalse(matches(tx,invoice,h,261))
        tx["in_msg"]["value"]=str(PRICE)
        tx["description"]["aborted"]=True
        self.assertFalse(matches(tx,invoice,h,261))
if __name__=="__main__": unittest.main()
