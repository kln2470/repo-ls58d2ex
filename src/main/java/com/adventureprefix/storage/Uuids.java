package com.adventureprefix.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import java.util.UUID;

final class Uuids {

    private Uuids() {
    }

    static String toCsv(List<UUID> uuids) {
        StringJoiner joiner = new StringJoiner(",");
        for (UUID id : uuids) {
            joiner.add(id.toString());
        }
        return joiner.toString();
    }

    static List<UUID> fromCsv(String csv) {
        List<UUID> list = new ArrayList<>();
        if (csv == null || csv.isBlank()) {
            return list;
        }
        for (String part : csv.split(",")) {
            String p = part.trim();
            if (!p.isEmpty()) {
                list.add(UUID.fromString(p));
            }
        }
        return list;
    }
}
