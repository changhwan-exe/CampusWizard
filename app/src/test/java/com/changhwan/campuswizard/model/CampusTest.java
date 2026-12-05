package com.changhwan.campuswizard.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.Test;

public class CampusTest {
    // 7호관(엘리베이터 없음), 19호관(있음). 7 -> 19 는 90초
    private static final String TABLE = "7,0,0,0,0/0,120/90\n19,0,0,1,120/90,0/0\n";

    private static Course room(String room) {
        return new Course("과목", room, Day.MON, 540, 600);
    }

    @Test
    public void roomIsReadAsBuildingAndFloor() {
        assertEquals(7, room("7-615").building());
        assertEquals(6, room("7-615").floor());
        assertEquals(5, room("19-502").floor());
        assertEquals(-1, room("공학관").building());
        assertEquals(1, room("공학관").floor());
    }

    @Test
    public void sameBuildingCountsOnlyFloors() {
        Campus c = Campus.parse(TABLE);
        assertEquals(1.5, c.minutes(room("7-615"), room("7-302")), 1e-9);   // 계단 3층
    }

    @Test
    public void otherBuildingGoesDownWalksAndClimbs() {
        Campus c = Campus.parse(TABLE);
        // 7호관 6층 -> 1층 계단 2.5, 걷기 1.5, 19호관 1층 -> 5층 엘리베이터 1.5
        assertEquals(5.5, c.minutes(room("7-615"), room("19-502")), 1e-9);
    }

    @Test
    public void unknownBuildingCostsNothing() {
        assertEquals(0, Campus.parse(TABLE).minutes(room("7-615"), room("99-101")), 1e-9);
    }

    @Test
    public void everyRoomInCourseFileIsInBuildingTable() throws Exception {
        Campus c = Campus.parse(Files.readString(Paths.get("src/main/res/raw/buildings.txt")));
        for (Section s : CourseCatalog.parse(Files.readString(Paths.get("src/main/res/raw/courses.txt")))) {
            for (Course m : s.meetings) assertTrue(m.room, c.has(m.building()));
        }
    }

    @Test
    public void overlapNeedsSameDayAndSharedTime() {
        Course a = new Course("a", "7-101", Day.MON, 540, 600);
        assertTrue(a.overlaps(new Course("b", "7-101", Day.MON, 570, 630)));
        assertEquals(false, a.overlaps(new Course("b", "7-101", Day.MON, 600, 660)));
        assertEquals(false, a.overlaps(new Course("b", "7-101", Day.TUE, 540, 600)));
    }
}
