import logging
import time
from urllib.parse import quote

from starlette.types import ASGIApp, Message, Receive, Scope, Send

logger = logging.getLogger("uvicorn.error")

HEALTH_PATH = "/api/v1/health"


class RequestLog:
    """Logs method, path, status and duration. Queries, headers and bodies are left out on purpose."""

    def __init__(self, app: ASGIApp) -> None:
        self.app = app

    async def __call__(self, scope: Scope, receive: Receive, send: Send) -> None:
        if scope["type"] != "http":
            await self.app(scope, receive, send)
            return

        # Stays 500 when the application fails before it answers.
        status = 500

        async def send_and_note_status(message: Message) -> None:
            nonlocal status
            if message["type"] == "http.response.start":
                status = message["status"]
            await send(message)

        started = time.perf_counter()
        try:
            await self.app(scope, receive, send_and_note_status)
        finally:
            # Docker calls the health route every few seconds, so only its failures are worth a line.
            if scope["path"] != HEALTH_PATH or status >= 400:
                duration_ms = (time.perf_counter() - started) * 1000
                # The path is quoted so that a line break in it cannot forge a log line.
                logger.info("%s %s %d %.0f ms", scope["method"], quote(scope["path"]), status, duration_ms)
