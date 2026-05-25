package org.report;

import org.data.ConsignmentRecord;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SheetConfig {

    public String sheetName;

    public Map<String, List<ConsignmentRecord>> headerData =
            new LinkedHashMap<>();

}