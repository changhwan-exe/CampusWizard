package com.changhwan.campuswizard.ui;

import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.Campus;
import com.changhwan.campuswizard.model.Section;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.util.ArrayList;

// 1. 과목(분반) 담기 화면: 목록과 버튼을 연결하고, 대화상자는 SectionDialog / CatalogDialog / ConfirmDialogs 가 맡음
public class MainActivity extends AppCompatActivity {

    ArrayList<Section> sections = new ArrayList<>();
    SectionAdapter adapter;
    TextView tvGroupCount, tvSectionCount, tvComboCount;
    View layoutEmpty, layoutListTitle;
    ListView listView;
    MaterialButton btnNext;
    ExtendedFloatingActionButton btnAdd;
    Campus campus;
    SectionDialog sectionDialog;
    CatalogDialog catalogDialog;
    ConfirmDialogs confirmDialogs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this, SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_main);
        Ui.applyInsets(findViewById(R.id.main), findViewById(R.id.layoutBottom));

        tvGroupCount = findViewById(R.id.tvGroupCount);
        tvSectionCount = findViewById(R.id.tvSectionCount);
        tvComboCount = findViewById(R.id.tvComboCount);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        layoutListTitle = findViewById(R.id.layoutListTitle);
        listView = findViewById(R.id.listView);
        btnNext = findViewById(R.id.btnNext);
        btnAdd = findViewById(R.id.btnAdd);
        MaterialButton btnSample = findViewById(R.id.btnSample);
        MaterialButton btnImport = findViewById(R.id.btnImport);
        ImageButton btnMore = findViewById(R.id.btnMore);

        campus = new Campus(getResources().getStringArray(R.array.buildings));

        // 화면이 다시 만들어져도 담은 분반 유지
        if (savedInstanceState != null) {
            sections.addAll(Section.fromLines(savedInstanceState.getStringArray("sections")));
        }

        adapter = new SectionAdapter(this, sections, campus);
        listView.setAdapter(adapter);

        // 대화상자들은 같은 목록(sections)을 고치고, 바뀌면 refresh() 를 부름
        Runnable onChanged = new Runnable() {
            @Override
            public void run() {
                refresh();
            }
        };
        sectionDialog = new SectionDialog(this, campus, sections, onChanged);
        catalogDialog = new CatalogDialog(this, campus, sections, onChanged);
        confirmDialogs = new ConfirmDialogs(this, sections, onChanged);

        btnSample.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                catalogDialog.loadSample();
            }
        });

        btnImport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                catalogDialog.show();
            }
        });

        btnAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                editSection(-1);
            }
        });

        // 눌러서 수정
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                editSection(position);
            }
        });

        // 길게 눌러서 삭제
        listView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                confirmDialogs.delete(position);
                return true;
            }
        });

        // 스크롤하면 추가 버튼 줄이기
        listView.setOnScrollListener(new android.widget.AbsListView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(android.widget.AbsListView view, int scrollState) {
            }

            @Override
            public void onScroll(android.widget.AbsListView view, int first, int visible, int total) {
                if (first > 0) btnAdd.shrink();
                else btnAdd.extend();
            }
        });

        // 더보기 메뉴
        btnMore.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                PopupMenu popup = new PopupMenu(MainActivity.this, v);
                getMenuInflater().inflate(R.menu.menu_main, popup.getMenu());
                popup.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
                    @Override
                    public boolean onMenuItemClick(MenuItem item) {
                        if (item.getItemId() == R.id.itemImport) {
                            catalogDialog.show();
                        } else if (item.getItemId() == R.id.itemSample) {
                            catalogDialog.loadSample();
                        } else if (item.getItemId() == R.id.itemClear) {
                            confirmDialogs.clear();
                        }
                        return true;
                    }
                });
                popup.show();
            }
        });

        btnNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(getApplicationContext(), ConditionActivity.class);
                intent.putExtra("sections", Section.toLines(sections));
                startActivity(intent);
            }
        });

        refresh();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putStringArray("sections", Section.toLines(sections));
    }

    // 수업 추가(index = -1) 또는 수정. 수정 대화상자의 "삭제"는 삭제 확인으로 이어짐
    void editSection(final int index) {
        sectionDialog.show(index, new Runnable() {
            @Override
            public void run() {
                confirmDialogs.delete(index);
            }
        });
    }

    // 그룹 번호 다시 매기고 화면 갱신
    void refresh() {
        Section.numbering(sections);
        tvGroupCount.setText(String.valueOf(Section.groupCount(sections)));
        tvSectionCount.setText(String.valueOf(Section.bundleCount(sections)));
        tvComboCount.setText(String.valueOf(Section.comboCount(sections)));

        boolean empty = sections.isEmpty();
        layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        listView.setVisibility(empty ? View.GONE : View.VISIBLE);
        layoutListTitle.setVisibility(empty ? View.INVISIBLE : View.VISIBLE);
        btnNext.setEnabled(!empty);
        btnNext.setText(empty ? "분반을 담으면 다음으로 갈 수 있어요" : "조건 고르러 가기");
        if (empty) btnAdd.extend();
        adapter.notifyDataSetChanged();
    }
}
