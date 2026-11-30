package com.changhwan.campuswizard;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// 에브리타임 공유 시간표 링크(https://everytime.kr/@xxxx)에서 과목·시간·강의실 가져오기
// 1) 링크에서 시간표 아이디 꺼내기  2) 에타 서버에 요청해서 XML 받기  3) XML 을 Section 으로 바꾸기
// ※ 에타가 공개한 API 가 아니라서 에타 쪽이 바뀌면 안 될 수 있음
public class EverytimeImporter {
    static final String API = "https://api.everytime.kr/find/timetable/table/friend";

    static final Pattern LINK = Pattern.compile("everytime\\.kr/@([A-Za-z0-9]+)");
    static final Pattern RAW_ID = Pattern.compile("^@?([A-Za-z0-9]{8,})$");
    static final Pattern SUBJECT = Pattern.compile("<subject\\b[^>]*>(.*?)</subject>", Pattern.DOTALL);
    static final Pattern NAME = Pattern.compile("<name\\s+value=\"([^\"]*)\"");
    static final Pattern DATA = Pattern.compile("<data\\b([^>]*?)/?>");
    static final Pattern ATTR = Pattern.compile("(\\w+)=\"([^\"]*)\"");

    // "https://everytime.kr/@4OY93SPzEMJYFKXmCvDh" -> "4OY93SPzEMJYFKXmCvDh" (아이디만 붙여넣어도 됨)
    static String extractId(String text) {
        if (text == null) return null;
        Matcher m = LINK.matcher(text);
        if (m.find()) return m.group(1);
        m = RAW_ID.matcher(text.trim());
        return m.matches() ? m.group(1) : null;
    }

    // 에타 서버에서 공유 시간표 XML 받기 (네트워크라서 반드시 작업 스레드에서 호출)
    static String download(String id) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(API).openConnection();
        try {
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");
            String body = "identifier=" + URLEncoder.encode(id, "UTF-8") + "&friendInfo=true";
            OutputStream out = conn.getOutputStream();
            out.write(body.getBytes("UTF-8"));
            out.close();

            if (conn.getResponseCode() != 200) {
                throw new IOException("서버 응답 " + conn.getResponseCode());
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line).append('\n');
            reader.close();
            return sb.toString();
        } finally {
            conn.disconnect();
        }
    }

    // 표 태그가 없으면 비공개 시간표이거나 잘못된 링크
    static boolean hasTable(String xml) {
        return xml != null && xml.contains("<table");
    }

    // XML -> Section 목록
    // <subject> 하나 = 분반 하나, 그 안의 <data day="0" starttime="108" endtime="126" place="7-211"/> 하나 = 수업 칸 하나
    // starttime, endtime 은 0시부터 5분 단위 (108 -> 540분 -> 09:00)
    static Importer.Result parse(String xml, Campus campus, int firstBundle) {
        Importer.Result result = new Importer.Result();
        int bundle = firstBundle;
        Matcher sm = SUBJECT.matcher(xml);
        while (sm.find()) {
            String body = sm.group(1);
            Matcher nm = NAME.matcher(body);
            if (!nm.find()) continue;
            String name = Importer.unescape(nm.group(1));

            Matcher dm = DATA.matcher(body);
            while (dm.find()) {
                HashMap<String, String> a = attrs(dm.group(1));
                if (!a.containsKey("day") || !a.containsKey("starttime") || !a.containsKey("endtime")) continue;
                String place = a.containsKey("place") ? Importer.unescape(a.get("place")) : "";
                try {
                    result.addSlot(name, Integer.parseInt(a.get("day").trim()),
                            Integer.parseInt(a.get("starttime").trim()) * 5,
                            Integer.parseInt(a.get("endtime").trim()) * 5, place, bundle, campus);
                } catch (NumberFormatException e) {
                    result.skipped.add(name + " (시간을 못 읽음)");   // 숫자가 아닌 값이 오면 그 칸만 건너뜀
                }
            }
            bundle++;
        }
        return result;
    }

    static HashMap<String, String> attrs(String text) {
        HashMap<String, String> map = new HashMap<>();
        Matcher m = ATTR.matcher(text);
        while (m.find()) map.put(m.group(1), m.group(2));
        return map;
    }
}
