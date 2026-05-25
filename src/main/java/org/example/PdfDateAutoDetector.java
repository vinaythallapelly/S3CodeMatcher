package org.example;

import java.text.DateFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.regex.*;
import java.util.stream.Collectors;

public class PdfDateAutoDetector {

    public static String extractYearMonthAuto(String filename, boolean useMonthName) {
        if (filename == null) return null;

        // Check if it's a timestamp-based file (e.g. returnslip-1716906376959.pdf)
        Pattern timestampPattern = Pattern.compile("-(\\d{13})\\.pdf");
        Matcher timestampMatcher = timestampPattern.matcher(filename);
        if (timestampMatcher.find()) {
            long timestamp = Long.parseLong(timestampMatcher.group(1));
            Date date = new Date(timestamp);
            return formatDate(date, useMonthName);
        }

        // Check if it's a code-based file (e.g. HC2405282001.pdf)
        Pattern codePattern = Pattern.compile("[A-Z]{2}(\\d{2})(\\d{2})(\\d{2})");
        Matcher codeMatcher = codePattern.matcher(filename);
        if (codeMatcher.find()) {
            String year = "20" + codeMatcher.group(1); // YY → YYYY
            String month = codeMatcher.group(2);       // MM
            String day = codeMatcher.group(3);         // DD
            return formatYearMonthDay(year, month, day, useMonthName);
        }

        // Unknown format
        return "Unknown file format: " + filename;
    }

    private static String formatYearMonthDay(String year, String month, String day, boolean useMonthName) {
        if (useMonthName) {
            int monthIndex = Integer.parseInt(month);
            String monthName = new DateFormatSymbols().getMonths()[monthIndex - 1];
            return year + "/" + monthName + "/" + day;
        } else {
            return year + "/" + month + "/" + day;
        }
    }

    private static String formatDate(Date date, boolean useMonthName) {
        SimpleDateFormat yearFormat = new SimpleDateFormat("yyyy");
        SimpleDateFormat monthFormat = new SimpleDateFormat(useMonthName ? "MMMM" : "MM");
        return yearFormat.format(date) + "/" + monthFormat.format(date);
    }

    private static String formatYearMonth(String year, String month, boolean useMonthName) {
        if (useMonthName) {
            int monthIndex = Integer.parseInt(month);
            String monthName = new DateFormatSymbols().getMonths()[monthIndex - 1];
            return year + "/" + monthName;
        } else {
            return year + "/" + month;
        }
    }

    public static List<String> convertCommaSeparatedStringToList(String input) {
        if (input == null || input.isEmpty()) {
            System.out.println("Input string is null or empty.");
            return Collections.emptyList();
        }

        return Arrays.stream(input.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    public static void main(String[] args) {
        List<String> strings = convertCommaSeparatedStringToList("CustomerAcknowledgementSlip-DC2410270228.pdf,CustomerAcknowledgementSlip-DC2505272069.pdf,CustomerAcknowledgementSlip-NC2107280408.pdf,CustomerAcknowledgementSlip-NC2012123185.pdf,CustomerAcknowledgementSlip-AC2103181389-2025-A.pdf,CustomerAcknowledgementSlip-NC2012200220.pdf,CustomerAcknowledgementSlip-NC2112200131.pdf,CustomerAcknowledgementSlip-AC2308012108.pdf,CustomerAcknowledgementSlip-AC2408150015.pdf,CustomerAcknowledgementSlip-NC2211257047.pdf,CustomerAcknowledgementSlip-NC2106100350.pdf,CustomerAcknowledgementSlip-NC2009159133.pdf,CustomerAcknowledgementSlip-NC2202021206DM-2138-A.pdf,CustomerAcknowledgementSlip-NC2109278015.pdf,CustomerAcknowledgementSlip-DC2412170080.pdf,CustomerAcknowledgementSlip-DC2211166302.pdf,CustomerAcknowledgementSlip-AC2503131179.pdf,CustomerAcknowledgementSlip-NC2203128019.pdf,CustomerAcknowledgementSlip-NC2006230286.pdf,CustomerAcknowledgementSlip-DC2411100392.pdf,CustomerAcknowledgementSlip-NC2411190174.pdf,CustomerAcknowledgementSlip-NC2012072137.pdf,CustomerAcknowledgementSlip-NC2007151102.pdf,CustomerAcknowledgementSlip-DC2406222360.pdf,CustomerAcknowledgementSlip-HC2303252200.pdf,CustomerAcknowledgementSlip-NC2112191019.pdf,CustomerAcknowledgementSlip-NC2011012076.pdf,CustomerAcknowledgementSlip-NC2011150072.pdf,CustomerAcknowledgementSlip-NC2110145001.pdf,CustomerAcknowledgementSlip-NC2112132494.pdf,CustomerAcknowledgementSlip-DC2210235062.pdf,CustomerAcknowledgementSlip-NC2505310002.pdf,CustomerAcknowledgementSlip-DC2303100051.pdf,CustomerAcknowledgementSlip-NC2110097056DM-2002-A.pdf,CustomerAcknowledgementSlip-DC2404254074.pdf,CustomerAcknowledgementSlip-NC2106262324.pdf,CustomerAcknowledgementSlip-NC2210232055DM-2002-A.pdf,CustomerAcknowledgementSlip-DC2311040035.pdf,CustomerAcknowledgementSlip-AC2501310798.pdf,CustomerAcknowledgementSlip-NC2301084819DM-2002-A.pdf,CustomerAcknowledgementSlip-AC2406030220.pdf,DeliveryOrder-DC2304040105-2013-A.pdf,DeliveryOrder-NC2110108137-2014-A.pdf,DeliveryOrder-DC2505180362-2013-A.pdf,DeliveryOrder-NC2207190116-2043-A.pdf,ProductDeliveryReceipt-NC2007230029-2043-A.pdf,DeliveryOrder-HC2401100006-2150-A.pdf,DeliveryOrder-NC2410150428-2493-A.pdf,DeliveryOrder-NC2107120059-2062-A.pdf,DeliveryOrder-NC2402050076-2150-A.pdf,DeliveryOrder-NC2402170047-2013-A.pdf,ProductDeliveryReceipt-NC2101312008-2143-A.pdf,DeliveryOrder-DC2210304131-2051-A.pdf,ProductDeliveryReceipt-DC2104290216-2051-A.pdf,DeliveryOrder-NC2112164042-2051-A.pdf,DeliveryOrder-HS2409217145-2051-A.pdf,DeliveryOrder-DC2308140018-2011-A.pdf,DeliveryOrder-NS2309053303-2236-A.pdf,ProductDeliveryReceipt-NC2010024031-2002-A.pdf,ProductDeliveryReceipt-NC2012129264-2143-A.pdf,DeliveryOrder-DC2312170589-2043-A.pdf,DeliveryOrder-DC2403084013-2051-A.pdf,DeliveryOrder-AC2501054553-2043-A.pdf,DeliveryOrder-NS2212171521-2236-A.pdf,ProductDeliveryReceipt-NC2011206060-2143-A.pdf,DeliveryOrder-HC2405310001-4084-A.pdf,ProductDeliveryReceipt-NC2007141032-2051-A.pdf,ProductDeliveryReceipt-NC2011191022-2043-A.pdf,DeliveryOrder-NC2304216009-2341-A.pdf,DeliveryOrder-DC2301050071-2016-A.pdf,DeliveryOrder-NC2111283313-2210-A.pdf,DeliveryOrder-NC2302175041-2043-A.pdf,DeliveryOrder-NC2212016005-2012-A.pdf,ProductDeliveryReceipt-NC2012117068-2123-A.pdf,DeliveryOrder-NC2405290016-2051-A.pdf,DeliveryOrder-DC2310081344-2043-A.pdf,ProductDeliveryReceipt-HC2009050004-2007-A.pdf,DeliveryOrder-DC2401244029-2043-A.pdf,DeliveryOrder-LC2401071216-2043-A.pdf,DeliveryOrder-LC2502190260-2051-A.pdf,DeliveryOrder-NC2310081529-2138-A.pdf,DeliveryOrder-DC2311042023-2035-A.pdf,ProductDeliveryReceipt-NC2008165015-2014-A.pdf,ProductDeliveryReceipt-NC2112285226-2143-A.pdf,DeliveryOrder-NC2109070011-2138-A.pdf,ProductDeliveryReceipt-NC2012210339-2136-A.pdf,DeliveryOrder-DC2312103295-2054-A.pdf,DeliveryOrder-NC2209078053-2136-A.pdf,ProductDeliveryReceipt-NC2011126476-2044-A.pdf,DeliveryOrder-DC2503170417-2442-A.pdf,OrderReceiptA-HC2504040058-2150-A.pdf,ProductReceipt-NC2101230007-2134-A(NONLAG).pdf,OrderReceiptB-DC2401230202-2062-A.pdf,OrderReceiptA-NC2411030607-2131-A.pdf,OrderReceiptA-DC2405139322-2051-A.pdf,OrderReceiptA-DC2310260108-2007-A.pdf,ProductReceipt-AC2105040552-2011-A(ReceiptA).pdf,OrderReceiptB-DC2111082570-2011-A.pdf,OrderReceiptB-DC2311261661-2035-A.pdf,ProductReceipt-HS2009104040-2051-A(NONLAG).pdf,ProductReceipt-NC2101147031-2102-A(NONLAG).pdf,OrderReceiptA-NC2412052370DM-2378-A.pdf,OrderReceiptA-NC2110110468-2043-A.pdf,OrderReceiptA-AC2410170925-2043-A.pdf,ProductReceipt-NC2103021023-2051-A(ReceiptA).pdf,OrderReceiptA-NS2209250077-2043-A.pdf,OrderReceiptA-DC2401030439-2043-A.pdf,OrderReceiptA-NC2202211141-2236-A.pdf,OrderReceiptA-HS2111078110-2051-A.pdf,OrderReceiptA-DC2408130263-2230-A.pdf,OrderReceiptA-NC2308196189DM-2044-A.pdf,OrderReceiptB-DC2312165902-2013-A.pdf,OrderReceiptA-AC2501280031-2025-A.pdf,OrderReceiptB-DC2403055022-2051-A.pdf,OrderReceiptA-HC2212197653-2051-A.pdf,ProductReceipt-HC2101200102-2051-A(LAG).pdf,OrderReceiptB-AC2411120001-3037-shres-A.pdf,OrderReceiptA-NC2503194095-2150-A.pdf,OrderReceiptA-NC2108230436-2117-A.pdf,OrderReceiptA-NC2303024010-2050-A.pdf,OrderReceiptA-DC2411190487-2051-A.pdf,OrderReceiptB-DC2309082251-2051-A.pdf,OrderReceiptB-DC2208043003-2013-A.pdf,OrderReceiptB-DC2412184142-2051-A.pdf,OrderReceiptA-DC2301074790-2043-A.pdf,OrderReceiptB-AC2301113064-2051-A.pdf,OrderReceiptA-NC2407070012DP-2091-A.pdf,OrderReceiptA-NC2205019003-2073-A.pdf,OrderReceiptA-NS2408093009-2117-A.pdf,OrderReceiptA-DC2503081216-2013-A.pdf,ProductReceipt-NC2006102088-2040-A(NONLAG).pdf,OrderReceiptA-DC2505023363-2051-A.pdf,OrderReceiptA-NC2409151223-2043-A.pdf,ProductReceipt-DC2009081009-2001-A(ReceiptB-NONLAG).pdf,OrderReceiptA-AC2404129276-2051-A.pdf,OrderReceiptB-DC2212120385-2051-A.pdf,OrderReceiptA-NC2404244028-2150-A.pdf,OrderReceiptA-AC2306121032-2028-A.pdf,OrderReceiptA-LC2402293104-2035-A.pdf,OrderReceiptB-DC2306224095-2051-A.pdf,ProductReciept-DC2005061004-2026-A.pdf,OrderReceiptB-DC2411211182-2043-A.pdf,OrderReceiptA-AC2408102207-2051-A.pdf,OrderReceiptA-DC2307074178-2043-A.pdf,cancelledorder-1624867235881.pdf,cancelledorder-1733868147010.pdf,cancelledorder-1699503529292.pdf,cancelledorder-1741928191238.pdf,cancelledorder-1660541286177.pdf,cancelledorder-1733319737935.pdf,cancelledorder-1663107908544.pdf,cancelledorder-1591619336722.pdf,cancelledorder-1613634755413.pdf,cancelledorder-1638155557148.pdf,cancelledorder-1708330821630.pdf,cancelledorder-1723429868578.pdf,cancelledorder-1615629155263.pdf,cancelledorder-1721085356253.pdf,cancelledorder-1726462395799.pdf,cancelledorder-1707994817922.pdf,cancelledorder-1749522852139.pdf,cancelledorder-1635318127350.pdf,cancelledorder-1598588590495.pdf,cancelledorder-1679892287834.pdf,cancelledorder-1694159060943.pdf,cancelledorder-1734613152467.pdf,cancelledorder-1688383733655.pdf,cancelledorder-1591773036375.pdf,cancelledorder-1730877193069.pdf,cancelledorder-1724319128227.pdf,cancelledorder-1639393746874.pdf,cancelledorder-1693725255265.pdf,cancelledorder-1705458983956.pdf,cancelledorder-1730522291508.pdf,cancelledorder-1646646963348.pdf,cancelledorder-1701844793950.pdf,cancelledorder-1726374652957.pdf,cancelledorder-1618213536773.pdf,cancelledorder-1737080597615.pdf,cancelledorder-1604996706107.pdf,cancelledorder-1599725260571.pdf,cancelledorder-1657794966944.pdf,cancelledorder-1694164639963.pdf,cancelledorder-1624670555947.pdf,cancelledorder-1711969002027.pdf,cancelledorder-1745045426813.pdf,cancelledorder-1733367615395.pdf,returnslip-1617590079271.pdf,returnslip-1727432084077.pdf,returnslip-1693301749487.pdf,returnslip-1734942351839.pdf,returnslip-1665746856351.pdf,returnslip-1616054554365.pdf,returnslip-1706497528914.pdf,returnslip-1623311894725.pdf,returnslip-1735909761171.pdf,returnslip-1659709810141.pdf,returnslip-1629707553653.pdf,returnslip-1667121275756.pdf,returnslip-1742205485962.pdf,returnslip-1699597518203.pdf,returnslip-1684492231008.pdf,returnslip-1665294697033.pdf,returnslip-1601727743377.pdf,returnslip-1657512701019.pdf,returnslip-1630335311438.pdf,returnslip-1669016326836.pdf,returnslip-1605840644589.pdf,returnslip-1594698688501.pdf,returnslip-1664798018730.pdf,returnslip-1622961373810.pdf,returnslip-1699759657549.pdf,returnslip-1723458631456.pdf,returnslip-1687930009668.pdf,returnslip-1715737913304.pdf,returnslip-1703760768717.pdf,returnslip-1594917409100.pdf,returnslip-1694170309850.pdf,returnslip-1694423151080.pdf,returnslip-1602495276029.pdf,returnslip-1673856851561.pdf,returnslip-1637133432669.pdf,returnslip-1656412710683.pdf,returnslip-1747312953125.pdf,returnslip-1749097517239.pdf,returnslip-1683428950276.pdf,returnslip-1690362738967.pdf,returnslip-1738471395213.pdf,returnslip-1676518998021.pdf,returnslip-1716478095056.pdf,returnslip-1678262158758.pdf,returnslip-1624347490023.pdf,returnslip-1643632394123.pdf,returnslip-1708431734983.pdf,returnslip-1643118158691.pdf,returnslip-1725622389921.pdf,returnslip-1699586478621.pdf,returnslip-1618926112322.pdf,returnslip-1698889517430.pdf,returnslip-1701670764264.pdf,returnslip-1720600912802.pdf,returnslip-1631848267612.pdf,returnslip-1700816029629.pdf,returnslip-1658658461281.pdf,returnslip-1621232380479.pdf,returnslip-1703047532140.pdf,returnslip-1667449277698.pdf,returnslip-1702178718226.pdf,returnslip-1736217977832.pdf,returnslip-1740645375824.pdf,returnslip-1694417627351.pdf,returnslip-1683976112932.pdf,returnslip-1695277756213.pdf,returnslip-1600671119084.pdf,returnslip-1620121190266.pdf,returnslip-1600846085889.pdf,returnslip-1693744057720.pdf,returnslip-1680146020508.pdf,returnslip-1739149994513.pdf,returnslip-1620367613374.pdf,returnslip-1696510998716.pdf,returnslip-1593443242352.pdf,returnslip-1671363315822.pdf,returnslip-1678087399662.pdf,returnslip-1706527637794.pdf,returnslip-1730374154649.pdf,returnslip-1667987785570.pdf,returnslip-1677225134269.pdf,returnslip-1720748862805.pdf,returnslip-1684633351322.pdf,returnslip-1655861233336.pdf,returnslip-1646364672280.pdf,returnslip-1708923265578.pdf,returnslip-1728886208956.pdf,returnslip-1698232834654.pdf,returnslip-1711069709040.pdf,returnslip-1676881077168.pdf,returnslip-1677645227421.pdf,returnslip-1666148979520.pdf,returnslip-1650437859786.pdf,returnslip-1745232397038.pdf,returnslip-1747570257039.pdf,returnslip-1632573939919.pdf");

        /*for (String file : strings) {
            System.out.println(file + " => " + extractYearMonthAuto(file, true));
        }*/
        System.out.println(extractYearMonthAuto("C2404300001", true));
    }
}
