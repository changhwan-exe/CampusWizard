package com.changhwan.campuswizard;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private List<Course> courses = new ArrayList<>();
    private View timetable;
    private TimetableController controller;
    private Button btnCreate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        timetable = findViewById(R.id.timetable);
        controller = new TimetableController(timetable);
        btnCreate = findViewById(R.id.btnCreate);

        btnCreate.setOnClickListener(v -> Toast.makeText(this, R.string.not_ready, Toast.LENGTH_SHORT).show());
        // TODO: 정식 흐름이 완성되면 제거. 누를 때마다 더미 시간표와 빈 화면을 오감
        findViewById(R.id.btnDebug).setOnClickListener(v -> {
            courses = courses.isEmpty() ? dummyCourses() : new ArrayList<>();
            refresh();
        });
        refresh();
    }

    private void refresh() {
        boolean empty = courses.isEmpty();
        btnCreate.setVisibility(empty ? View.VISIBLE : View.GONE);
        timetable.setVisibility(empty ? View.GONE : View.VISIBLE);
        controller.show(courses);
    }

    // 개설강좌(res/raw/courses.txt) 일부를 따라 만든 겹치지 않는 시간표
    private static List<Course> dummyCourses() {
        List<Course> list = new ArrayList<>();
        list.add(new Course("모바일프로그래밍", "교수F", "19-509", Day.MON, 11 * 60, 12 * 60));
        list.add(new Course("모바일프로그래밍", "교수F", "19-509", Day.WED, 9 * 60, 11 * 60));
        list.add(new Course("컴퓨터구조", "교수E", "7-611", Day.MON, 12 * 60, 15 * 60));
        list.add(new Course("데이터통신", "교수C", "7-613", Day.MON, 15 * 60, 17 * 60));
        list.add(new Course("데이터통신", "교수C", "7-613", Day.WED, 14 * 60, 15 * 60));
        list.add(new Course("시스템프로그래밍", "교수D", "7-221", Day.WED, 12 * 60, 13 * 60));
        list.add(new Course("시스템프로그래밍", "교수D", "7-221", Day.FRI, 10 * 60, 12 * 60));
        list.add(new Course("자료구조및알고리즘", "교수B", "7-615", Day.TUE, 15 * 60, 16 * 60 + 30));
        list.add(new Course("자료구조및알고리즘", "교수B", "7-615", Day.FRI, 15 * 60, 16 * 60 + 30));
        list.add(new Course("인공지능기초및응용", "교수A", "19-502", Day.WED, 17 * 60, 18 * 60));
        list.add(new Course("인공지능기초및응용", "교수A", "19-502", Day.THU, 16 * 60, 18 * 60));
        return list;
    }
}
