import logging
import mimetypes
from collections.abc import AsyncIterator
from contextlib import asynccontextmanager
from os import PathLike, stat_result
from pathlib import Path

from fastapi import APIRouter, FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from fastapi.staticfiles import StaticFiles
from psycopg import DataError, OperationalError
from psycopg.errors import ForeignKeyViolation
from starlette.responses import Response
from starlette.types import Scope

from app.config import Settings
from app.database import Db, create_pool
from app.middleware import RequestLog
from app.routes import auth, cars, me
from app.schemas import ErrorBody
from app.security import LoginLimiter

STATIC = Path(__file__).parents[1] / "static"
mimetypes.add_type("model/gltf-binary", ".glb")
logger = logging.getLogger("uvicorn.error")


@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncIterator[None]:
    app.state.settings = Settings.from_env()
    app.state.login_limiter = LoginLimiter()
    app.state.pool = create_pool()
    app.state.pool.open()
    try:
        yield
    finally:
        app.state.pool.close()


class CachedStaticFiles(StaticFiles):
    # Short, because a file can be replaced under the same name. After that the ETag avoids a new download.
    CACHE_CONTROL = "public, max-age=3600"

    def file_response(
        self, full_path: str | PathLike[str], stat_result: stat_result, scope: Scope, status_code: int = 200
    ) -> Response:
        response = super().file_response(full_path, stat_result, scope, status_code)
        response.headers["Cache-Control"] = self.CACHE_CONTROL
        return response


app = FastAPI(title="DriveView API", lifespan=lifespan)
app.add_middleware(RequestLog)


@app.exception_handler(Exception)
def unexpected_error(_: Request, __: Exception) -> JSONResponse:
    # The server still logs the traceback; the client only learns that something failed.
    return JSONResponse({"detail": "Internal server error"}, 500)


@app.exception_handler(OperationalError)
def database_unavailable(_: Request, error: OperationalError) -> JSONResponse:
    logger.error("Database error: %s", error)
    return JSONResponse({"detail": "Database unavailable"}, 503)


@app.exception_handler(DataError)
def invalid_value(_: Request, __: DataError) -> JSONResponse:
    return JSONResponse({"detail": "Invalid value"}, 422)


@app.exception_handler(ForeignKeyViolation)
def missing_reference(_: Request, error: ForeignKeyViolation) -> JSONResponse:
    if (error.diag.constraint_name or "").endswith("_user_id_fkey"):
        return JSONResponse({"detail": "Account no longer exists"}, 401)
    return JSONResponse({"detail": "Car not found"}, 404)


@app.exception_handler(RequestValidationError)
def invalid_request(_: Request, error: RequestValidationError) -> JSONResponse:
    # The default handler echoes the input, which can contain a password.
    problems = [
        {"field": field_name(item), "message": item["msg"].removeprefix("Value error, ")} for item in error.errors()
    ]
    return JSONResponse({"detail": "Invalid request", "errors": problems}, 422)


def field_name(problem: dict) -> str | None:
    if problem["type"] == "json_invalid":
        return None
    # The first part only says where the value was: body, query or path.
    return ".".join(str(part) for part in problem["loc"][1:]) or None


api = APIRouter(prefix="/api/v1", responses={422: {"model": ErrorBody}, "default": {"model": ErrorBody}})


@api.get("/health")
def health(db: Db) -> dict[str, str]:
    db.execute("SELECT 1")
    return {"status": "ok"}


api.include_router(auth.router)
api.include_router(cars.router)
api.include_router(me.router)
app.include_router(api)
app.mount("/api/v1/models", CachedStaticFiles(directory=STATIC / "models"))
app.mount("/api/v1/images", CachedStaticFiles(directory=STATIC / "images"))
