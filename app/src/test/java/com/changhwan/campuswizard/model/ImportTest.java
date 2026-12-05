package com.changhwan.campuswizard.model;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.ArrayList;

// 불러온 수업 합치기와 과목명 정리 확인
public class ImportTest {

    Campus campus = new Campus(new String[]{"7,0,0,1", "19,100,0,1"});

    @Test
    public void mergeSkipsDuplicates() {
        ArrayList<Section> list = new ArrayList<>();
        Importer.Result r = new Importer.Result();
        r.addSlot("A", 0, 540, 630, "7-211", 0, campus);   // 월 1~2교시
        r.addSlot("A", 2, 540, 570, "7-211", 0, campus);   // 수 1교시
        assertEquals(0, Importer.merge(list, r.sections));
        assertEquals(2, list.size());
        Section.numbering(list);

        // 같은 분반을 다시 불러오면 건너뜀 (수업 칸 순서가 달라도)
        ArrayList<Section> again = new ArrayList<>();
        again.add(copy(list.get(1), 9));
        again.add(copy(list.get(0), 9));
        assertEquals(1, Importer.merge(list, again));
        assertEquals(2, list.size());
        assertEquals(1, Section.groupSizes(list)[0]);   // 분반 1개 (수업 칸 2개)
    }

    @Test
    public void cleanName() {
        assertEquals("인공지능기초및응용", Importer.cleanName("인공지능기초 및응용"));
        assertEquals("인공지능기초및응용", Importer.cleanName(" 인공지능기초  및 응용 "));
        assertEquals("College English 1", Importer.cleanName("College  English 1"));
        assertEquals("AI 기초", Importer.cleanName("AI 기초"));
        assertEquals("모바일프로그래밍", Importer.cleanName("모바일,프로그래밍"));   // 쉼표는 저장 형식 구분자
    }

    static Section copy(Section s, int bundle) {
        Section t = new Section(s.name, s.day, s.start, s.end, s.building, s.room);
        t.bundle = bundle;
        return t;
    }
}
