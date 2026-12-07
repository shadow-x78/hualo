## Summary

-

## Verification

- [ ] `./gradlew :cleanroom-fcm:test :core-contracts:test :relay-protocol:test :relay-tls:test`
- [ ] `./gradlew :cleanroom-core:assembleDebug :control-app:assembleDebug :relay-sender:assembleDebug :store-stub:assembleDebug`
- [ ] app `lintDebug` tasks
- [ ] `python3 tools/audit-dependencies.py`
- [ ] installed on the PPA-LX2 when the change touches the core or apps

## Notes

- [ ] No token, key, notification payload or personal data is logged or committed.
- [ ] Current docs and both `strings.xml` locales are updated.
