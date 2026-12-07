package com.lapx.pipeline;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** End to end on one small file per crawler format. */
class MergeToolTest {

    @TempDir
    Path dir;

    @Test
    void mergesAllFourFormats() throws Exception {
        Path raw = Files.createDirectories(dir.resolve("raw"));
        Files.writeString(raw.resolve("canada_computers_laptops.csv"), """
                Category,Product Name,Price,Product URL
                "Windows Laptops","HP Laptop 15.6"" AMD Ryzen 7-7730U 16GB 512GB","$899.00","https://www.canadacomputers.com/en/windows-laptops/293923/hp-15.html"
                "2026-11-04T18:40:51|laptop",,,
                """);
        Files.writeString(raw.resolve("Newegg_Laptops_2026-11-25_121549.csv"), """
                Item ID,Title,Price,Shipping,Product Link
                "34-1","HP Laptop 15.6"" AMD Ryzen 7 7730U 16GB 512GB SSD","849.99","Free Shipping","https://www.newegg.ca/hp-15/p/N82E1683400001"
                "34-1","HP Laptop 15.6"" AMD Ryzen 7 7730U 16GB 512GB SSD","849.99","Free Shipping","https://www.newegg.ca/hp-15/p/N82E1683400001?Item=dup"
                "34-2","Targus 15.6 inch Laptop Backpack","79.99","Free Shipping","https://www.newegg.ca/targus/p/N82E1683400002"
                """);
        Files.writeString(raw.resolve("PCCanada_All_Laptops_Fast_2026-12-01_014241.csv"), """
                Item ID,Title,Price,Shipping,Product Link
                "20T00025CA","Lenovo ThinkPad T14s 14' Notebook - Intel Core i5 10th Gen i5-10310U - 8 GB - 256 GB SSD","1299.99","Free Shipping","https://www.pc-canada.com/item/lenovo-thinkpad-t14s/20t00025ca"
                """);
        Files.writeString(raw.resolve("HomeGadgets_All_Laptops_2026_11_26_02_24_07.csv"), """
                Title,Price,PageNumber,URL
                "HP Laptop 15.6' AMD Ryzen 7 7730U 16GB 512GB Laptop from $829.99 Compare 3 retailers","$3489.99","1","https://www.homegadgets.ca/laptops/hp-15-ryzen-7"
                """);

        MergeTool.Result r = MergeTool.merge(List.of(raw.resolve("canada_computers_laptops.csv"),
                raw.resolve("Newegg_Laptops_2026-11-25_121549.csv"), raw.resolve("PCCanada_All_Laptops_Fast_2026-12-01_014241.csv"),
                raw.resolve("HomeGadgets_All_Laptops_2026_11_26_02_24_07.csv")), dir.resolve("out"));

        assertEquals(7, r.rowsRead());
        assertEquals(4, r.merged());
        assertEquals(1, r.duplicates());
        assertEquals(1, r.rejectReasons().get("missing product URL"));
        assertEquals(1, r.rejectReasons().get("no laptop specs found in title"));
        assertEquals(1, r.multiSiteGroups());   // the HP on CC, Newegg and HomeGadgets

        List<CSVRecord> rows;
        try (Reader in = Files.newBufferedReader(r.mergedFile())) {
            rows = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build().parse(in).getRecords();
        }
        CSVRecord hg = rows.stream().filter(x -> x.get("source_site").equals("HomeGadgets")).findFirst().orElseThrow();
        assertEquals("829.99", hg.get("price_cad"));
        assertEquals("16", hg.get("ram_gb"));
        assertEquals("Ryzen 7 7730U", hg.get("cpu_model"));
        assertEquals("3", hg.get("group_offer_count"));
        assertEquals("true", hg.get("is_lowest_in_group"));
        assertEquals("2026-11-26", hg.get("scraped_date"));
        assertTrue(hg.get("lapx_id").matches("HG-[0-9A-F]{8}"));
        CSVRecord pc = rows.stream().filter(x -> x.get("source_site").equals("PC Canada")).findFirst().orElseThrow();
        assertEquals("Core i5-10310U", pc.get("cpu_model"));
        assertEquals("Business", pc.get("segment"));
        assertTrue(Files.exists(r.rejectedFile()));
    }
}
