package org.baanet.baaapp.Csv;

import java.io.IOException;
import java.io.PushbackReader;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

final class CsvRecordReader {
    private enum State { START, UNQUOTED, QUOTED, AFTER_QUOTE }

    private final PushbackReader input;
    private boolean beginning = true;

    CsvRecordReader(Reader input) {
        this.input = new PushbackReader(input, 1);
    }

    List<String> next() throws IOException {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        State state = State.START;
        for (int c; (c = input.read()) != -1; ) {
            if (beginning) {
                beginning = false;
                if (c == '\uFEFF') continue;
            }
            if (state == State.QUOTED) {
                if (c == '"') state = State.AFTER_QUOTE;
                else field.append((char) c);
                continue;
            }
            if (c == ',') {
                fields.add(field.toString());
                field.setLength(0);
                state = State.START;
            } else if (c == '\r' || c == '\n') {
                if (c == '\r') {
                    int following = input.read();
                    if (following != '\n' && following != -1) input.unread(following);
                }
                fields.add(field.toString());
                return fields;
            } else if (c == '"' && (state == State.START || state == State.AFTER_QUOTE)) {
                if (state == State.AFTER_QUOTE) field.append('"');
                state = State.QUOTED;
            } else {
                if (state == State.AFTER_QUOTE || c == '"') {
                    throw new IOException("Invalid CSV quoting");
                }
                field.append((char) c);
                state = State.UNQUOTED;
            }
        }
        if (state == State.QUOTED) throw new IOException("Unclosed CSV quoted field");
        if (state == State.START && fields.isEmpty()) return null;
        fields.add(field.toString());
        return fields;
    }
}
