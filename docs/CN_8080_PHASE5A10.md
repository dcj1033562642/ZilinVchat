# Phase 5A10 — service native-entry isolation

5A9 successfully cleared the official account timeline and survived two restarts. The service entry invoked onEnterAsync and its native_clear_task but never observed data_change; the model stayed 1/0/1. In 5A8 host operation the native task itself saved the root before the business call. In 5A9 module operation the root was saved and the business routine dispatched before that task completed. This is a testable ordering difference, not proof of causation.

3220 only: preserve official and ordinary paths; for service invoke the existing real manager and callback only, with no parallel module root save or jx1.n#b. Keep bounded verification. Add nine fixed metadata-only trace points for page preparation and relevant manager calls, no arguments/content logged. If native-only does not clear the upstream model, compare to a manual service page entry without tapping a notification; only if that fails, tap a notification in a separate trace. No fallback SQL, synthetic events, automatic page navigation or retries.

Android compile and device behavior remain to be verified.
