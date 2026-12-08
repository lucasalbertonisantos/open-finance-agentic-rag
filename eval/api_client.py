"""Client of the assistant API for the evaluation, with the Python standard library only.

Logs in as an administrator: the email comes from EVAL_EMAIL and the password is typed, so it is
never stored in a file or in the shell history. The access token is refreshed when it expires.
"""

import getpass
import json
import os
import time
import urllib.error
import urllib.request

DEFAULT_BASE_URL = "https://rag.lucasalbertoni.dev"
RETRIED_STATUSES = {429, 500, 502, 503, 504}


class ApiError(Exception):
    """An answer of the API that is not a success."""

    def __init__(self, status, body):
        super().__init__(f"HTTP {status}: {body[:300]}")
        self.status = status
        self.body = body


class ApiClient:
    """Calls the API as an administrator."""

    def __init__(self, base_url=None, timeout=180):
        self.base_url = (base_url or os.environ.get("EVAL_BASE_URL") or DEFAULT_BASE_URL).rstrip("/")
        self.timeout = timeout
        self.access_token = None
        self.refresh_token = None

    def login(self):
        """Logs in with EVAL_EMAIL and a typed password."""
        email = os.environ.get("EVAL_EMAIL") or input("Email do ADMIN: ").strip()
        password = getpass.getpass("Senha: ")
        # Not a browser: asks for the refresh token in the body instead of the HttpOnly cookie
        self._store(self._send("POST", "/api/auth/login",
                               {"email": email, "password": password, "refreshTokenInBody": True}, auth=False))

    def search(self, question, limit, mode=None, tuning=None):
        """Finds the passages of a question without asking the model.

        mode is HYBRID or VECTOR; tuning holds settings of the hybrid search to try
        (keywordWeight, maxTermFrequency, keywordNormalization).
        """
        body = {"question": question, "limit": limit, **(tuning or {})}
        if mode:
            body["mode"] = mode
        return self.post("/api/admin/search", body)

    def ask(self, question, model):
        """Asks the model, with the tokens used in the answer."""
        return self.post("/api/questions", {"question": question, "model": model})

    def post(self, path, body, attempts=4):
        """Sends a request, refreshing the token once and retrying temporary errors with backoff."""
        refreshed = False
        for attempt in range(attempts):
            try:
                return self._send("POST", path, body)
            except ApiError as error:
                if error.status == 401 and not refreshed:
                    self._refresh()
                    refreshed = True
                    continue
                if error.status not in RETRIED_STATUSES or attempt == attempts - 1:
                    raise
            except (urllib.error.URLError, TimeoutError):
                if attempt == attempts - 1:
                    raise
            time.sleep(5 * 2 ** attempt)
        raise RuntimeError("unreachable")

    def _refresh(self):
        self._store(self._send("POST", "/api/auth/refresh", {"refreshToken": self.refresh_token}, auth=False))

    def _store(self, tokens):
        self.access_token = tokens["accessToken"]
        self.refresh_token = tokens["refreshToken"]

    def _send(self, method, path, body, auth=True):
        headers = {"Content-Type": "application/json", "Accept": "application/json"}
        if auth:
            headers["Authorization"] = "Bearer " + self.access_token
        request = urllib.request.Request(self.base_url + path, data=json.dumps(body).encode("utf-8"),
                                         headers=headers, method=method)
        try:
            with urllib.request.urlopen(request, timeout=self.timeout) as response:
                return json.loads(response.read().decode("utf-8"))
        except urllib.error.HTTPError as error:
            raise ApiError(error.code, error.read().decode("utf-8", "replace")) from None
