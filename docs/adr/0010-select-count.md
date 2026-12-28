# ADR-0010 · Select count

- **Status:** Proposed
- **Date:** 2026-11-28

## Context

Process "SELECT COUNT(*)" queries. This implementation connect: Main CLI entrypoint, Schema class, new QueryService. Use
this rules to process query:

```
select count(*) from apples     → 4
SELECT COUNT(*) FROM APPLES     → 4     keywords AND table names are case-insensitive
select count(*) from apples;    → 4     a trailing ';' is accepted
select count(*) from nope       → Error: in prepare, no such table: nope
```

## Decision

- Use hierarchy of classes to represent input SQL queries. It includes sealed Query interface with parse method and
  several implementations for different type of queries: select, select count, update and other. In this task, implement
  only select count. To clarify type of queries the app can use exhaustive switch case by class - more robust in compare
  to string comparison (for alternative solution).
- Dont implement classes and logic for future tasks - implement only minimum required to current tasks. Implement only
  SelectCount record with one attribute - table name. In the future tasks, will be added addition types of queries and
  extend the SelectCount class (adding WHERE as attribute).
- Use Cursor to calculate count of rows instead of page header info. It creates rows just to count, but in the future,
  using this approach, more simple to implement filtering.
- Create QueryService with method that will operate Schema, Cursor and other classes.
- For case when no table with name from SQL query or exist index or other type except table - throw the
  InvalidTableException. In this case, the CLI (main class) caches exception from the QueryService and print string
  `no such table: <name>` to stderr, exit code 1
- Parsing rules:
    - Keywords are case-insensitive.
    - The table name is matched case-insensitively against SchemaEntry.name().
    - A trailing ; is optional.
    - Ignore extra whitespace, for example count( * ) and several spaces.
- Anything that does not match `SELECT COUNT(*) FROM <name> [;]` is rejected with throwing exception
  UnsupportedOperationException.
- The Query and QueryService are in the query package, and that QueryService uses schema and btree. Both are downward
  imports, so ADR-0001 is respected.
- The `count(*)` is only supported now. Other variants of count, like `count(1)`, `count(column_name)` are rejected and
  app throws IllegalArgumentException.

## Alternatives considered

- Use single class for representing all types of queries. In this case, to clarifying type of queries, the app should
  use string comparison.
- Implement all types of classes and add all possible attributes to them. This solution creates many no needed (for
  current task) classes.
- Use page header value to calculate row numbers. It is faster approach in compare to iterating over all rows; but it
  has two strong disadvantage in the future: a) it does not work with interior page type, because those type of the
  table rows are pointer to other pages, not data b) this approach lead to many changes when count query will apply
  filters and limits.
- Silently skip (or parse but not use) info from WHERE and LIMIT clauses from the input query. In this case, use can get
  invalid and un-expected results.

## Consequences

- (-) Iterate over row (create rows) just for counting. A lot of work during conversing bytes to object ROW just to
  increment counter.
- (+) Prepare to the future tasks, where filtering and working with no-leaf tables only the Cursor will be changed, the
  selectCount stay the same.
- (+) Use minimum implementation needed for current tasks, dont implement no-needed classes and logic. Simplify reading
  and supporting app.
- (+) Use exhaustiveness switch-case construction for clarifying type of the SQL query instead of string comparison. It
  is more robust approach.
- (-) In case root page is interior, the CLI throws Unsupported exception.
- (-)  Quoted identifiers and table names with spaces are not supported
