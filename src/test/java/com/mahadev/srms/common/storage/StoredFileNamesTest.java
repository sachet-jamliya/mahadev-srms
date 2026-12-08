package com.mahadev.srms.common.storage;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StoredFileNamesTest {

    // 2026-12-01 16:30:45 in India
    private static final Instant AT = Instant.parse("2026-12-01T11:00:45Z");

    @Test
    void buildsFolderAndMeaningfulName() {
        assertEquals("CUST-0001/CUST-0001_Kavita-Patel_Aadhaar-Front_20261201-163045",
                StoredFileNames.customerFile("CUST-0001", "Kavita Patel", "Aadhaar-Front", AT));
        assertEquals("CUST-0001/CUST-0001_Kavita-Patel_Insurance_MP09AB4321_20261201-163045",
                StoredFileNames.customerFile("CUST-0001", "Kavita Patel", "Insurance", "MP09AB4321", AT));
    }

    @Test
    void keepsOnlySafeCharacters() {
        assertEquals("Surya-K-Sharma", StoredFileNames.slug("  Sürya K. / Sharma!! ", 30, "Customer"));
        assertEquals("Customer", StoredFileNames.slug("श्री", 30, "Customer"));
        assertEquals("Customer", StoredFileNames.slug(null, 30, "Customer"));
        assertEquals("etc-passwd", StoredFileNames.slug("../etc/passwd", 30, "x"));
    }

    @Test
    void capsLongNamesSoPathsFitTheColumn() {
        String path = StoredFileNames.customerFile("CUST-123456", "A Very Long Business Customer Name Private Limited",
                "GST-Certificate", AT);
        assertTrue(path.length() + ".pdf".length() <= 100, path);
        assertTrue(path.contains("_A-Very-Long-Business-Customer_"), path);
    }

    @Test
    void readsFileNameAndExtension() {
        assertEquals("CUST-0001_X_PAN-Card_20261201-163045.jpg",
                StoredFileNames.fileNameOf("CUST-0001/CUST-0001_X_PAN-Card_20261201-163045.jpg"));
        assertEquals("uuid.pdf", StoredFileNames.fileNameOf("uuid.pdf"));
        assertEquals(".png", StoredFileNames.extensionOf("a/b.PNG"));
    }
}
