package com.changhwan.campuswizard.model;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// 보고서용 수치: 개설강좌(courses.txt)의 분반으로 조건별 1위 조합을 계산해서 build/report_numbers.txt 에 적음
// (arrays.xml 의 건물 좌표나 courses.txt 를 바꾼 뒤 다시 돌리면 보고서 수치를 새로 얻을 수 있음)
public class ReportNumbersTest {

    static String[] readArray(String xml, String name) {
        Matcher m = Pattern.compile("<string-array name=\"" + name + "\">(.*?)</string-array>", Pattern.DOTALL)
                .matcher(xml);
        if (!m.find()) throw new AssertionError(name + " 없음");
        ArrayList<String> items = new ArrayList<>();
        Matcher im = Pattern.compile("<item>(.*?)</item>").matcher(m.group(1));
        while (im.find()) items.add(im.group(1).trim());
        return items.toArray(new String[0]);
    }

    @Test
    public void printSampleResults() throws Exception {
        String xml = new String(Files.readAllBytes(new File("src/main/res/values/arrays.xml").toPath()),
                StandardCharsets.UTF_8);
        Campus campus = new Campus(readArray(xml, "buildings"));
        String courses = new String(Files.readAllBytes(new File("src/main/res/raw/courses.txt").toPath()),
                StandardCharsets.UTF_8);
        ArrayList<Section> sections = new ArrayList<>(CourseListImporter.parse(courses, campus, 0).sections);
        Section.numbering(sections);

        File out = new File("build/report_numbers.txt");
        try (PrintWriter w = new PrintWriter(out, "UTF-8")) {
            w.println("과목 " + Section.groupCount(sections) + "개, 분반 " + Section.bundleCount(sections)
                    + "개, 시간을 따지기 전 조합 " + Section.comboCount(sections) + "개");
            String[] names = {"동선 우선", "공강 우선", "늦게 시작"};
            boolean[][] frees = {new boolean[5], {false, true, false, false, false}};   // 화요일 공강
            for (boolean[] free : frees) {
                for (int p = 0; p < 3; p++) {
                    ArrayList<Combination> r = new TimetableMaker(campus).make(sections, free, p);
                    StringBuilder sb = new StringBuilder();
                    sb.append(free[1] ? "화 공강" : "공강 없음").append(" / ").append(names[p])
                            .append(" -> ").append(r.size()).append("개");
                    if (!r.isEmpty()) {
                        Combination c = r.get(0);
                        sb.append(" | 1위: ").append(c.totalDistance).append("m, ").append(c.totalMinutes)
                                .append("분, 등교 ").append(c.classDays).append("일, 계단 ")
                                .append(c.stairFloors).append("층, 최고 ").append(c.maxFloor)
                                .append("층, 첫 교시 ").append(c.firstPeriod).append(", 점수 ")
                                .append(String.format("%.1f", c.score)).append(" | ");
                        for (Section s : c.sections) {
                            sb.append(s.name).append(' ').append(Section.DAYS.charAt(s.day))
                                    .append(s.start).append('-').append(s.end).append(' ')
                                    .append(s.roomText()).append("; ");
                        }
                    }
                    w.println(sb);
                }
            }
        }
        assertTrue(out.exists());
    }
}
