package com.changhwan.campuswizard;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.graphics.Rect;
import android.net.Uri;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;

// 1. 과목(분반) 담기 화면
public class MainActivity extends AppCompatActivity {

    static final int[] DAY_IDS = {R.id.rbDay0, R.id.rbDay1, R.id.rbDay2, R.id.rbDay3, R.id.rbDay4};

    ArrayList<Section> sections = new ArrayList<>();
    SectionAdapter adapter;
    TextView tvGroupCount, tvSectionCount, tvComboCount;
    View layoutEmpty, layoutListTitle;
    ListView listView;
    MaterialButton btnNext;
    ExtendedFloatingActionButton btnAdd;
    Campus campus;            // 호관 목록, 엘리베이터 여부 (arrays.xml 의 buildings)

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

        // 화면이 다시 만들어져도(다크모드 전환 등) 담은 분반 유지
        if (savedInstanceState != null) {
            sections.addAll(Section.fromLines(savedInstanceState.getStringArray("sections")));
        }

        adapter = new SectionAdapter(this, sections, campus);
        listView.setAdapter(adapter);

        btnSample.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadSample();
            }
        });

        btnImport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showImportChooser();
            }
        });

        btnAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSectionDialog(-1);
            }
        });

        // 눌러서 수정
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                showSectionDialog(position);
            }
        });

        // 길게 눌러서 삭제
        listView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                confirmDelete(position);
                return true;
            }
        });

        // 목록을 내리면 추가 버튼을 작게 줄여서 목록을 가리지 않게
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

        // 오른쪽 위 더보기 메뉴 (PopupMenu)
        btnMore.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                PopupMenu popup = new PopupMenu(MainActivity.this, v);
                getMenuInflater().inflate(R.menu.menu_main, popup.getMenu());
                popup.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
                    @Override
                    public boolean onMenuItemClick(MenuItem item) {
                        if (item.getItemId() == R.id.itemImport) {
                            showImportChooser();
                        } else if (item.getItemId() == R.id.itemSample) {
                            loadSample();
                        } else if (item.getItemId() == R.id.itemClear) {
                            confirmClear();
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

    // arrays.xml 의 샘플 분반 불러오기 (이미 담은 게 있으면 먼저 물어봄)
    void loadSample() {
        if (sections.isEmpty()) {
            fillSample();
            return;
        }
        dialogBuilder()
                .setTitle("샘플로 바꿀까요?")
                .setMessage("지금 담은 분반 " + Section.bundleCount(sections) + "개가 샘플 분반으로 바뀌어요.")
                .setPositiveButton("바꾸기", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        fillSample();
                    }
                })
                .setNegativeButton("취소", null)
                .show();
    }

    void fillSample() {
        sections.clear();
        for (String line : getResources().getStringArray(R.array.sample_sections)) {
            sections.add(Section.fromLine(line));
        }
        refresh();
        Toast.makeText(getApplicationContext(), "샘플 분반 " + Section.bundleCount(sections) + "개를 담았어요",
                Toast.LENGTH_SHORT).show();
    }

    void confirmClear() {
        if (sections.isEmpty()) return;
        dialogBuilder()
                .setTitle("모두 지울까요?")
                .setMessage("담은 분반 " + Section.bundleCount(sections) + "개가 모두 지워져요.")
                .setPositiveButton("모두 지우기", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        sections.clear();
                        refresh();
                    }
                })
                .setNegativeButton("취소", null)
                .show();
    }

    // 분반 삭제. 월·수처럼 수업 칸이 여러 개인 분반은 "분반 전체"와 "이 칸만" 중에서 고름
    void confirmDelete(final int position) {
        final Section s = sections.get(position);
        StringBuilder slots = new StringBuilder();
        int count = 0;
        for (Section t : sections) {
            if (t.sameBundle(s)) {
                slots.append("\n· ").append(t.timeText()).append(" · ").append(t.roomText()).append("호");
                count++;
            }
        }
        MaterialAlertDialogBuilder builder = dialogBuilder()
                .setTitle("분반 삭제")
                .setNegativeButton("취소", null);
        if (count == 1) {
            builder.setMessage(s.name + " " + String.format("%02d", s.no) + "분반을 지울까요?" + slots)
                    .setPositiveButton("삭제", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            sections.remove(position);
                            refresh();
                        }
                    });
        } else {
            builder.setMessage(s.name + " " + String.format("%02d", s.no) + "분반은 수업이 " + count
                            + "칸이에요." + slots + "\n\n한 칸만 지우면 나머지 칸만 남은 분반이 돼요.")
                    .setPositiveButton("분반 전체 삭제", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            for (int i = sections.size() - 1; i >= 0; i--) {   // 뒤에서부터 지워야 위치가 안 밀림
                                if (sections.get(i).sameBundle(s)) sections.remove(i);
                            }
                            refresh();
                        }
                    })
                    .setNeutralButton("이 칸만", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            sections.remove(position);
                            refresh();
                        }
                    });
        }
        builder.show();
    }

    // 분반 추가(editIndex = -1) 또는 수정(editIndex = 목록 위치) 대화상자
    void showSectionDialog(final int editIndex) {
        final View dialogView = View.inflate(MainActivity.this, R.layout.dialog_add_section, null);
        final AutoCompleteTextView etName = dialogView.findViewById(R.id.etName);
        final RadioGroup rgDay = dialogView.findViewById(R.id.rgDay);
        final Spinner spStart = dialogView.findViewById(R.id.spStart);
        final Spinner spEnd = dialogView.findViewById(R.id.spEnd);
        final TextView tvTimePreview = dialogView.findViewById(R.id.tvTimePreview);
        final EditText etRoom = dialogView.findViewById(R.id.etRoom);
        final View layoutRoomPreview = dialogView.findViewById(R.id.layoutRoomPreview);
        final ImageView ivRoomIcon = dialogView.findViewById(R.id.ivRoomIcon);
        final TextView tvRoomPreview = dialogView.findViewById(R.id.tvRoomPreview);
        LinearLayout layoutBuildingChips = dialogView.findViewById(R.id.layoutBuildingChips);

        // 이미 담은 과목명 자동완성 (같은 과목에 분반을 더 담을 때 오타 방지)
        ArrayList<String> names = new ArrayList<>();
        for (Section s : sections) {
            if (!names.contains(s.name)) names.add(s.name);
        }
        etName.setAdapter(new ArrayAdapter<>(this, R.layout.item_spinner_dropdown, names));

        String[] periods = getResources().getStringArray(R.array.periods);
        spStart.setAdapter(makeSpinnerAdapter(periods));
        spEnd.setAdapter(makeSpinnerAdapter(periods));

        // 수정이면 원래 값 채우기, 추가면 1~3교시 기본값
        if (editIndex >= 0) {
            Section s = sections.get(editIndex);
            etName.setText(s.name);
            rgDay.check(DAY_IDS[s.day]);
            spStart.setSelection(s.start - 1);
            spEnd.setSelection(s.end - 1);
            etRoom.setText(s.roomText());
        } else {
            spEnd.setSelection(2);
        }
        updateRoomPreview(etRoom.getText().toString(), layoutRoomPreview, ivRoomIcon, tvRoomPreview);

        // 강의실을 입력하는 동안 "7호관 2층 · 엘리베이터 있어요" 를 바로 보여줌
        etRoom.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                updateRoomPreview(text.toString(), layoutRoomPreview, ivRoomIcon, tvRoomPreview);
            }
        });

        // 호관 칩: 누르면 "7-" 까지 채우고 커서를 끝으로
        for (final int no : campus.numbers) {
            TextView chip = new TextView(this);
            chip.setText(no + "호관");
            chip.setTextSize(13);
            chip.setTextColor(getColor(R.color.ink2));
            chip.setBackgroundResource(R.drawable.bg_pill);
            chip.setBackgroundTintList(ColorStateList.valueOf(getColor(R.color.field)));
            int h = Ui.dp(this, 12), v = Ui.dp(this, 7);
            chip.setPadding(h, v, h, v);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    etRoom.setText(no + "-");
                    etRoom.setSelection(etRoom.length());
                    etRoom.requestFocus();
                }
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMarginEnd(Ui.dp(this, 6));
            layoutBuildingChips.addView(chip, params);
        }
        updateTimePreview(tvTimePreview, spStart.getSelectedItemPosition() + 1,
                spEnd.getSelectedItemPosition() + 1);

        // 시작 교시가 끝 교시보다 늦어지지 않게 서로 맞춰줌
        spStart.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (spEnd.getSelectedItemPosition() < position) spEnd.setSelection(position);
                updateTimePreview(tvTimePreview, position + 1,
                        Math.max(position, spEnd.getSelectedItemPosition()) + 1);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        spEnd.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (spStart.getSelectedItemPosition() > position) spStart.setSelection(position);
                updateTimePreview(tvTimePreview,
                        Math.min(position, spStart.getSelectedItemPosition()) + 1, position + 1);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        MaterialAlertDialogBuilder dlg = dialogBuilder();
        dlg.setTitle(editIndex >= 0 ? "분반 수정" : "분반 추가");
        dlg.setView(dialogView);
        dlg.setPositiveButton(editIndex >= 0 ? "저장" : "담기", null);
        dlg.setNegativeButton("취소", null);
        if (editIndex >= 0) dlg.setNeutralButton("삭제", null);
        final AlertDialog dialog = dlg.show();

        // 확인 버튼: 입력이 잘못되면 대화상자를 닫지 않고 알려줌
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String name = etName.getText().toString().trim().replace(",", " ");
                if (name.isEmpty()) {
                    etName.setError("과목명을 입력해 주세요");
                    etName.requestFocus();
                    return;
                }
                int day = 0;
                for (int i = 0; i < DAY_IDS.length; i++) {
                    if (rgDay.getCheckedRadioButtonId() == DAY_IDS[i]) day = i;
                }
                int start = spStart.getSelectedItemPosition() + 1;
                int end = spEnd.getSelectedItemPosition() + 1;
                int[] room = Section.parseRoom(etRoom.getText().toString());
                if (room == null || !campus.has(room[0])) {
                    etRoom.setError(room == null ? "7-211 처럼 호관-호수로 입력해 주세요"
                            : room[0] + "호관은 캠퍼스 지도에 없어요");
                    etRoom.requestFocus();
                    return;
                }
                Section added = new Section(name, day, start, end, room[0], room[1]);

                // 같은 과목에 똑같은 시간 분반이 이미 있으면 막기
                for (int i = 0; i < sections.size(); i++) {
                    Section s = sections.get(i);
                    if (i != editIndex && s.name.equals(name) && s.day == day
                            && s.start == start && s.end == end) {
                        Toast.makeText(getApplicationContext(), "같은 시간 분반이 이미 있어요",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                }
                if (editIndex >= 0) {
                    added.bundle = sections.get(editIndex).bundle;   // 같은 분반의 다른 수업 칸과 계속 묶이게
                    sections.set(editIndex, added);
                } else {
                    sections.add(added);
                }
                refresh();
                dialog.dismiss();
            }
        });

        if (editIndex >= 0) {
            android.widget.Button btnDelete = dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
            btnDelete.setTextColor(getColor(R.color.warn));
            btnDelete.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                    confirmDelete(editIndex);
                }
            });
        }
    }

    // 시간표 불러오기: 어디서 가져올지 아이콘 카드 3개로 고르기 (setView 커스텀 대화상자)
    void showImportChooser() {
        View dialogView = View.inflate(MainActivity.this, R.layout.dialog_import_chooser, null);
        final AlertDialog dialog = dialogBuilder()
                .setTitle("어디서 불러올까요?")
                .setView(dialogView)
                .setNegativeButton("취소", null)
                .show();

        View.OnClickListener listener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                int id = v.getId();
                if (id == R.id.choiceExcel) {
                    excelPicker.launch(new String[]{
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "application/vnd.ms-excel", "application/octet-stream"});
                } else if (id == R.id.choiceCatalog) {
                    showCatalogDialog();
                } else if (id == R.id.choiceImage) {
                    imagePicker.launch(new PickVisualMediaRequest.Builder()
                            .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                            .build());
                } else {
                    showLinkDialog();
                }
            }
        };
        dialogView.findViewById(R.id.choiceCatalog).setOnClickListener(listener);
        dialogView.findViewById(R.id.choiceExcel).setOnClickListener(listener);
        dialogView.findViewById(R.id.choiceImage).setOnClickListener(listener);
        dialogView.findViewById(R.id.choiceLink).setOnClickListener(listener);
    }

    // 0) 개설강좌: res/raw/courses.txt (UWINS 강의시간 조회 표를 복사해 붙여넣은 글자)에서 과목 고르기
    //    학기가 바뀌면 courses.txt 내용만 새 표로 바꾸면 됨
    void showCatalogDialog() {
        final Importer.Result all;
        try (InputStream in = getResources().openRawResource(R.raw.courses)) {
            all = CourseListImporter.parse(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8),
                    campus, Section.nextBundle(sections));
        } catch (IOException e) {
            showImportError("개설강좌 목록을 읽지 못했어요.");
            return;
        }
        final String[] names = all.courses.toArray(new String[0]);
        String[] labels = new String[names.length];
        for (int i = 0; i < names.length; i++) {
            ArrayList<Integer> bundles = new ArrayList<>();
            for (Section s : all.sections) {
                if (s.name.equals(names[i]) && !bundles.contains(s.bundle)) bundles.add(s.bundle);
            }
            labels[i] = names[i] + "  (분반 " + bundles.size() + "개)";
        }
        final boolean[] checked = new boolean[names.length];
        dialogBuilder()
                .setTitle("담을 과목을 골라 주세요")
                .setMultiChoiceItems(labels, checked, new DialogInterface.OnMultiChoiceClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which, boolean isChecked) {
                        checked[which] = isChecked;
                    }
                })
                .setPositiveButton("담기", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Importer.Result picked = new Importer.Result();
                        for (int i = 0; i < names.length; i++) {
                            if (!checked[i]) continue;
                            picked.courses.add(names[i]);
                            for (Section s : all.sections) if (s.name.equals(names[i])) picked.sections.add(s);
                        }
                        if (picked.courses.isEmpty()) return;
                        String error = applyResult(picked);
                        if (error != null) showImportError(error);
                    }
                })
                .setNegativeButton("취소", null)
                .show();
    }

    // 1) UWIN 엑셀: 파일 고르기 -> zip 풀어서 표 읽기
    final ActivityResultLauncher<String[]> excelPicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), new ActivityResultCallback<Uri>() {
                @Override
                public void onActivityResult(Uri uri) {
                    if (uri == null) return;   // 고르지 않고 돌아옴
                    String error;
                    try (InputStream in = getContentResolver().openInputStream(uri)) {
                        Importer.Result result = UwinImporter.read(in, campus, Section.nextBundle(sections));
                        error = result == null
                                ? "시간표 모양의 엑셀이 아니에요.\nUWIN 수강 시간표에서 내려받은 .xlsx 파일을 골라 주세요."
                                : applyResult(result);
                    } catch (Exception e) {
                        error = "파일을 읽지 못했어요.\n.xlsx 형식인지 확인해 주세요. (.xls 는 안 돼요)";
                    }
                    if (error != null) showImportError(error);
                }
            });

    // 2) 캡처 이미지: 사진 고르기 -> ML Kit 한국어 글자 인식 -> 글자 위치로 표 읽기
    final ActivityResultLauncher<PickVisualMediaRequest> imagePicker = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), new ActivityResultCallback<Uri>() {
                @Override
                public void onActivityResult(Uri uri) {
                    if (uri != null) readImage(uri);
                }
            });

    void readImage(Uri uri) {
        final Bitmap bitmap;
        try {
            // getPixel 로 색을 읽어야 해서 소프트웨어 비트맵으로 불러옴
            ImageDecoder.Source source = ImageDecoder.createSource(getContentResolver(), uri);
            bitmap = ImageDecoder.decodeBitmap(source, new ImageDecoder.OnHeaderDecodedListener() {
                @Override
                public void onHeaderDecoded(ImageDecoder decoder, ImageDecoder.ImageInfo info, ImageDecoder.Source src) {
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    // 카메라 사진처럼 아주 큰 이미지는 긴 변을 2000px 로 줄임 (메모리 부족 방지, 캡처는 대부분 그대로)
                    int w = info.getSize().getWidth(), h = info.getSize().getHeight();
                    int longSide = Math.max(w, h);
                    if (longSide > 2000) decoder.setTargetSize(w * 2000 / longSide, h * 2000 / longSide);
                }
            });
        } catch (IOException | OutOfMemoryError e) {
            showImportError("이미지를 열지 못했어요.");
            return;
        }
        Toast.makeText(getApplicationContext(), "이미지에서 글자를 읽는 중이에요…", Toast.LENGTH_SHORT).show();

        final TextRecognizer recognizer = TextRecognition.getClient(new KoreanTextRecognizerOptions.Builder().build());
        // 리스너에 액티비티를 같이 넘기면, 글자를 읽는 동안 화면을 나가도(onStop) 리스너가 자동으로 풀려서
        // 사라진 화면에 대화상자를 띄우다 앱이 죽는 일이 없음
        recognizer.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener(MainActivity.this, new OnSuccessListener<Text>() {
                    @Override
                    public void onSuccess(Text text) {
                        recognizer.close();
                        // 인식 결과를 "글자 + 위치" 줄 목록으로
                        ArrayList<TimetableOcr.Line> lines = new ArrayList<>();
                        for (Text.TextBlock block : text.getTextBlocks()) {
                            for (Text.Line line : block.getLines()) {
                                Rect r = line.getBoundingBox();
                                if (r != null) {
                                    lines.add(new TimetableOcr.Line(line.getText(), r.left, r.top, r.right, r.bottom));
                                }
                            }
                        }
                        TimetableOcr ocr = new TimetableOcr(lines, new TimetableOcr.Pixels() {
                            @Override
                            public int width() {
                                return bitmap.getWidth();
                            }

                            @Override
                            public int height() {
                                return bitmap.getHeight();
                            }

                            @Override
                            public int rgb(int x, int y) {
                                return bitmap.getPixel(x, y);
                            }
                        });
                        String error;
                        try {
                            Importer.Result result = ocr.read(campus, Section.nextBundle(sections));
                            error = ocr.error != null && result.sections.isEmpty()
                                    ? ocr.error + ".\n시간표 전체가 보이게 캡처한 이미지를 골라 주세요."
                                    : applyResult(result);
                        } catch (RuntimeException e) {
                            error = "이미지에서 시간표 모양을 찾지 못했어요.";
                        }
                        if (error != null) showImportError(error);
                    }
                })
                .addOnFailureListener(MainActivity.this, new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {
                        recognizer.close();
                        showImportError("글자를 읽지 못했어요. 다른 이미지로 다시 해 주세요.");
                    }
                });
    }

    // 3) 에브리타임 공유 링크: 네트워크는 작업 스레드에서, 화면 갱신은 runOnUiThread 로
    void showLinkDialog() {
        View dialogView = View.inflate(MainActivity.this, R.layout.dialog_import, null);
        final EditText etLink = dialogView.findViewById(R.id.etLink);
        final View layoutStatus = dialogView.findViewById(R.id.layoutStatus);
        final ProgressBar pbImport = dialogView.findViewById(R.id.pbImport);
        final TextView tvStatus = dialogView.findViewById(R.id.tvStatus);

        // 클립보드에 에타 링크가 있으면 미리 붙여넣기
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        ClipData clip = clipboard.getPrimaryClip();
        if (clip != null && clip.getItemCount() > 0 && clip.getItemAt(0).getText() != null) {
            String text = clip.getItemAt(0).getText().toString();
            if (text.contains("everytime.kr/@")) etLink.setText(text.trim());
        }

        final AlertDialog dialog = dialogBuilder()
                .setTitle("에브리타임에서 불러오기")
                .setView(dialogView)
                .setPositiveButton("불러오기", null)
                .setNegativeButton("취소", null)
                .show();
        final android.widget.Button btnOk = dialog.getButton(AlertDialog.BUTTON_POSITIVE);

        btnOk.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final String id = EverytimeImporter.extractId(etLink.getText().toString());
                if (id == null) {
                    showImportStatus(layoutStatus, pbImport, tvStatus, false,
                            "everytime.kr/@ 로 시작하는 시간표 링크를 붙여넣어 주세요");
                    return;
                }
                showImportStatus(layoutStatus, pbImport, tvStatus, true, "시간표를 불러오는 중이에요");
                btnOk.setEnabled(false);
                etLink.setEnabled(false);

                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        String xml;
                        try {
                            xml = EverytimeImporter.download(id);
                        } catch (IOException e) {
                            xml = null;
                        }
                        final String response = xml;
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                // 기다리는 동안 화면이 닫혔거나 다시 만들어졌으면(화면 회전 등) 아무것도 안 함
                                if (isFinishing() || isDestroyed() || !dialog.isShowing()) return;
                                btnOk.setEnabled(true);
                                etLink.setEnabled(true);
                                String error;
                                if (response == null) {
                                    error = "불러오지 못했어요. 인터넷 연결을 확인해 주세요";
                                } else if (!EverytimeImporter.hasTable(response)) {
                                    error = "시간표를 찾을 수 없어요. 링크가 맞는지, 에타에서 시간표가 공개돼 있는지 확인해 주세요";
                                } else {
                                    try {
                                        error = applyResult(EverytimeImporter.parse(response, campus,
                                                Section.nextBundle(sections)));
                                    } catch (RuntimeException e) {
                                        error = "시간표 내용을 읽지 못했어요. 엑셀이나 캡처 이미지로 불러와 주세요";
                                    }
                                }
                                if (error == null) {
                                    dialog.dismiss();
                                } else {
                                    showImportStatus(layoutStatus, pbImport, tvStatus, false, error);
                                }
                            }
                        });
                    }
                }).start();
            }
        });
    }

    // 불러온 수업 칸을 목록에 합치고 결과를 알려줌. 담을 게 없으면 오류 문장을 돌려줌
    String applyResult(Importer.Result result) {
        if (result.sections.isEmpty()) {
            if (result.skipped.isEmpty()) return "시간표에서 수업을 찾지 못했어요";
            return "담을 수 있는 수업이 없어요\n" + joinLines(result.skipped, 3);
        }
        int before = sections.size();
        int duplicates = Importer.merge(sections, result.sections);
        int added = sections.size() - before;
        refresh();

        String message = added > 0
                ? "과목 " + result.courses.size() + "개에서 수업 " + added + "칸을 담았어요."
                : "불러온 분반 " + duplicates + "개가 모두 이미 담겨 있어요.";
        if (added > 0 && duplicates > 0) message += "\n이미 담은 분반 " + duplicates + "개는 건너뛰었어요.";
        if (!result.skipped.isEmpty()) {
            message += "\n\n담지 못한 수업 " + result.skipped.size() + "칸\n" + joinLines(result.skipped, 5);
        }
        if (added > 0) {
            message += "\n\n잘못 읽힌 칸은 목록에서 눌러서 고칠 수 있어요."
                    + " 같은 분반인데 과목명이 다르게 읽혔다면 지우고 다시 담아 주세요.";
        }
        dialogBuilder()
                .setTitle(added > 0 ? "시간표를 불러왔어요" : "새로 담을 분반이 없어요")
                .setMessage(message)
                .setPositiveButton("확인", null)
                .show();
        return null;
    }

    void showImportError(String message) {
        dialogBuilder()
                .setTitle("불러오지 못했어요")
                .setMessage(message)
                .setPositiveButton("확인", null)
                .show();
    }

    void showImportStatus(View layout, ProgressBar pb, TextView tv, boolean loading, String text) {
        layout.setVisibility(View.VISIBLE);
        pb.setVisibility(loading ? View.VISIBLE : View.GONE);
        tv.setText(text);
        tv.setTextColor(getColor(loading ? R.color.primary : R.color.warn));
    }

    // 목록을 "· 항목" 줄로, 너무 많으면 "외 n칸"
    static String joinLines(ArrayList<String> items, int max) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size() && i < max; i++) {
            if (i > 0) sb.append('\n');
            sb.append("· ").append(items.get(i));
        }
        if (items.size() > max) sb.append("\n외 ").append(items.size() - max).append("칸");
        return sb.toString();
    }

    // 모든 대화상자를 같은 흰색 둥근 모양으로
    MaterialAlertDialogBuilder dialogBuilder() {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(MainActivity.this);
        builder.setBackground(getDrawable(R.drawable.bg_dialog));
        return builder;
    }

    ArrayAdapter<String> makeSpinnerAdapter(String[] items) {
        ArrayAdapter<String> a = new ArrayAdapter<>(this, R.layout.item_spinner, items);
        a.setDropDownViewResource(R.layout.item_spinner_dropdown);
        return a;
    }

    void updateTimePreview(TextView tv, int start, int end) {
        tv.setText(Section.periodStart(start) + " ~ " + Section.periodEnd(end)
                + "  ·  " + (end - start + 1) + "시간 수업");
    }

    // "7-" 또는 "7" 에서 호관 번호만 꺼냄
    static int buildingOf(String text) {
        return Integer.parseInt(text.trim().replace("-", ""));
    }

    // 강의실 입력칸 아래 미리보기: 맞게 입력하면 보라색, 틀리면 빨간색
    void updateRoomPreview(String text, View box, ImageView icon, TextView tv) {
        int[] room = Section.parseRoom(text);
        boolean ok = false;
        if (text.trim().isEmpty()) {
            tv.setText("호관-호수로 입력하면 층은 알아서 계산해요");
            icon.setImageResource(R.drawable.ic_school);
            ok = true;
        } else if (room == null && text.trim().matches("\\d{1,3}-?") && campus.has(buildingOf(text))) {
            // 아직 입력 중 ("7-"): 호관 정보만 먼저 보여주고 호수를 이어서 입력하라고 안내
            int no = buildingOf(text);
            tv.setText(campus.buildingText(no) + "  ·  호수를 이어서 입력");
            icon.setImageResource(campus.elevator[no] ? R.drawable.ic_elevator : R.drawable.ic_stairs);
            ok = true;
        } else if (room == null) {
            tv.setText("7-211 처럼 호관-호수로 입력해 주세요");
            icon.setImageResource(R.drawable.ic_warning);
        } else if (!campus.has(room[0])) {
            tv.setText(room[0] + "호관은 캠퍼스 지도에 없어요");
            icon.setImageResource(R.drawable.ic_warning);
        } else {
            int floor = Section.floorOf(room[1]);
            boolean lift = campus.elevator[room[0]];
            String how;
            if (lift) how = "엘리베이터 있어요";
            else if (floor == 1) how = "1층이라 계단 없어요";
            else how = "엘리베이터 없이 계단 " + (floor - 1) + "층";
            tv.setText(room[0] + "호관 " + floor + "층  ·  " + how);
            icon.setImageResource(lift ? R.drawable.ic_elevator : R.drawable.ic_stairs);
            ok = true;
        }
        int fg = getColor(ok ? R.color.primary : R.color.warn);
        tv.setTextColor(fg);
        icon.setImageTintList(ColorStateList.valueOf(fg));
        box.setBackgroundTintList(ColorStateList.valueOf(getColor(ok ? R.color.primary_soft : R.color.warn_soft)));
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
