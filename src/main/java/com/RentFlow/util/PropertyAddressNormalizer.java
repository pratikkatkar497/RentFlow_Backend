
package com.RentFlow.util;

import java.util.Locale;

public final class PropertyAddressNormalizer {

    private PropertyAddressNormalizer() {
        // Utility class
    }

    public static String normalize(String value) {
        if (value == null) {
            return "";
        }

        // Ignore every whitespace character and capitalization.
        return value
                .trim()
                .replaceAll("\\s+", "")
                .toLowerCase(Locale.ROOT);
    }

    public static String buildKey(
            String addressLine1,
            String addressLine2,
            String city,
            String state,
            String country,
            String postalCode) {

        return normalize(addressLine1)
                + "|" + normalize(addressLine2)
                + "|" + normalize(city)
                + "|" + normalize(state)
                + "|" + normalize(country)
                + "|" + normalize(postalCode);
    }
}
