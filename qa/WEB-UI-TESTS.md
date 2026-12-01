# Web UI 0.35.17
- Android 15+ edge-to-edge: root insets system bars, cutout, IME. Test portrait, landscape, Fold folded/unfolded, keyboard, large fonts.
- Main Web screen: choose current chat, list, explicit test send, start/stop. Separate scrollable settings dialog. No chat controls under status/nav bars.
- Test: choose target, confirm fixed labelled text, verify visible outgoing message. No local model, no incoming-message body read, no retry on unknown result. Prepare and commit separated by 300 ms; stop on changed destination, sender, draft, modal. Click is not delivery confirmation.
- Screenshot preference persisted once; protected by default until explicit choice, reapply on resume; other sensitive screens unchanged. Telegram protection remains.
- Explicit chat selection stores encrypted bookmark metadata; no auto-start or automatic account identity verification. Reopen saved target only after confirming account, then reselect. Model preference persisted. No background Web operation, no generic incoming reply; only explicit fresh commands. Test all on actual Android/Web session.
- Synthetic adapter smoke tests: 38 passed before commit.
