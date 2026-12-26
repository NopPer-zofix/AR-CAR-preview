from collections.abc import Iterator
from typing import Annotated

from fastapi import Depends, Request
from psycopg import Connection
from psycopg.rows import dict_row
from psycopg_pool import ConnectionPool


def create_pool() -> ConnectionPool:
    return ConnectionPool(
        # UTC keeps "+02:00" out of timestamps; a client that puts one in a URL would send the plus as a space.
        kwargs={"row_factory": dict_row, "connect_timeout": 3, "options": "-c timezone=UTC"},
        min_size=1,
        max_size=10,
        timeout=3,
        check=ConnectionPool.check_connection,
        open=False,
    )


def get_connection(request: Request) -> Iterator[Connection]:
    with request.app.state.pool.connection() as connection:
        yield connection


# Function scope commits before the response is sent.
Db = Annotated[Connection, Depends(get_connection, scope="function")]
