# Test session login and profiles in Postman

Import `RoomSync.postman_collection.json`. In the collection's **Variables** tab, set local `email` and `password` values for an existing RoomSync test account. The exported collection contains no credentials. Keep credentials local and do not export/share populated password or token variables.

Start the backend, then send requests **1 through 5 in order** (or run the collection). Both CSRF requests automatically save the returned token. Login clears the old token, so request 3 obtains the fresh token required by request 4. Request bodies are built with JSON serialization so quotation marks in a password do not break the JSON.

Postman must retain the `JSESSIONID` cookie from the CSRF response. For these requests, **Settings > Disable cookie jar** must be **off**. Keep the same hostname and backend process throughout the flow. A Chrome login does not authenticate Postman.

Request 4 creates or replaces the logged-in account's basic profile. It uses the `displayName` and `searchIntent` collection variables; omitted optional profile fields are cleared. Use a test account or set these values deliberately. Creating a profile defaults its search status to `PAUSED`.

CSRF failures return 403 with a specific code: `CSRF_SESSION_REQUIRED` means the session cookie is absent/expired; `CSRF_TOKEN_REQUIRED` means the token was not supplied as the expected header/form field; `CSRF_TOKEN_INVALID` means it is stale or does not match the session. Fetch CSRF again in Postman, retain its cookie, and retry. Putting `X-CSRF-TOKEN` in Query Params does not supply the header.
