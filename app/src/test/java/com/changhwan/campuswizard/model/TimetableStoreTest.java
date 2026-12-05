package com.changhwan.campuswizard.model;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class TimetableStoreTest {
    @Test
    public void formatThenParseGivesSameCourses() {
        List<Course> before = Arrays.asList(
                new Course("모바일프로그래밍", "19-509", Day.WED, 540, 660),
                new Course("컴퓨터구조", "7-611", Day.MON, 720, 900));
        List<Course> after = TimetableStore.parse(TimetableStore.format(before));
        assertEquals(2, after.size());
        for (int i = 0; i < 2; i++) {
            assertEquals(before.get(i).name, after.get(i).name);
            assertEquals(before.get(i).room, after.get(i).room);
            assertEquals(before.get(i).day, after.get(i).day);
            assertEquals(before.get(i).startMin, after.get(i).startMin);
            assertEquals(before.get(i).endMin, after.get(i).endMin);
        }
    }

    @Test
    public void brokenLinesAreSkipped() {
        assertEquals(1, TimetableStore.parse("짧은 줄\n이름\t7-1\t9\t540\t600\n이름\t7-1\t2\tabc\t600\n이름\t7-1\t2\t540\t600\n").size());
    }

    @Test
    public void dayOfMapsWeekdaysAndWeekend() {
        assertEquals(Day.MON, Day.of(java.time.DayOfWeek.MONDAY));
        assertEquals(Day.FRI, Day.of(java.time.DayOfWeek.FRIDAY));
        assertEquals(null, Day.of(java.time.DayOfWeek.SATURDAY));
        assertEquals(null, Day.of(java.time.DayOfWeek.SUNDAY));
        assertEquals("09:05", Course.clock(545));
    }
}
