package net.porplenko.sqlite.query;

import java.util.Arrays;
import java.util.Optional;
import net.porplenko.sqlite.btree.Cursor;
import net.porplenko.sqlite.common.exceptions.InvalidTableException;
import net.porplenko.sqlite.io.Pager;
import net.porplenko.sqlite.page.DatabaseHeader;
import net.porplenko.sqlite.schema.Schema;
import net.porplenko.sqlite.schema.SchemaEntry;

public class QueryService {
    final private Pager pager;
    final private Schema schema;
    final private DatabaseHeader databaseHeader;

    public QueryService(Pager pager) {
        this.pager = pager;
        schema = new Schema(pager);
        databaseHeader = DatabaseHeader.parse(pager.readPage(1));
    }

    public long selectCount(Query.SelectCountQuery query) {
        Optional<SchemaEntry> maybeSchemaEntry = Arrays.stream(schema.getSchemas()).filter(
            schemaEntry -> schemaEntry.type() == SchemaEntry.SchemaEntryType.TABLE &&
                schemaEntry.name().equalsIgnoreCase(query.table())).findFirst();
        if (maybeSchemaEntry.isEmpty()) {
            throw new InvalidTableException("no such table: %s".formatted(query.table()));
        }
        Cursor cursor = new Cursor(pager, maybeSchemaEntry.get().rootPage(), databaseHeader);
        int cnt = 0;
        while (cursor.hasNext()) {
            cursor.next();
            // filter row in the future
            cnt++;
        }
        return cnt;
    }
}
