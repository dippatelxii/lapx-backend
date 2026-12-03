package com.lapx.export;

import com.lapx.dto.response.ComparisonDto;
import com.lapx.dto.response.LaptopDto;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Writes the comparison as CSV: one row per specification, one column per laptop. */
@Component
public class CsvComparisonExporter implements ComparisonExporter {

    @Override
    public byte[] export(ComparisonDto comparison) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (var writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
             var csv = new CSVPrinter(writer, CSVFormat.DEFAULT)) {
            out.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});   // UTF-8 BOM so Excel shows accents/quotes correctly
            List<String> header = new ArrayList<>();
            header.add("Specification");
            comparison.laptops().stream().map(LaptopDto::title).forEach(header::add);
            csv.printRecord(header);
            for (var e : comparison.rows().entrySet()) {
                List<String> record = new ArrayList<>();
                record.add(e.getKey());
                e.getValue().forEach(v -> record.add(v == null ? "" : v));
                csv.printRecord(record);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    @Override public String contentType()   { return "text/csv; charset=UTF-8"; }
    @Override public String fileExtension() { return "csv"; }
}
