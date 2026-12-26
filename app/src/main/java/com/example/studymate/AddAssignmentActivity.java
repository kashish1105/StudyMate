package com.example.studymate;

import android.Manifest;
import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.example.studymate.database.DatabaseHelper;
import com.example.studymate.models.Assignment;
import com.example.studymate.models.Subject;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class AddAssignmentActivity extends AppCompatActivity {

    private EditText etTitle;
    private Spinner spinnerSubject, spinnerPriority;
    private TextView tvSelectedDate, tvFormHeader;
    private Button btnPickDate, btnSave;
    private String selectedDate = "";
    private int selectedYear = 0, selectedMonth = 0, selectedDay = 0;
    private DatabaseHelper dbHelper;

    private boolean isEdit = false;
    private int editId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_assignment);

        // Android 13+ Notification Permission Request
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        dbHelper = new DatabaseHelper(this);

        tvFormHeader = findViewById(R.id.tvFormHeader);
        etTitle = findViewById(R.id.etTitle);
        spinnerSubject = findViewById(R.id.spinnerSubject);
        spinnerPriority = findViewById(R.id.spinnerPriority);
        tvSelectedDate = findViewById(R.id.tvSelectedDate);
        btnPickDate = findViewById(R.id.btnPickDate);
        btnSave = findViewById(R.id.btnSave);

        // Load Subjects into Spinner
        List<String> subjectNames = new ArrayList<>();
        for (Subject s : dbHelper.getAllSubjects()) {
            subjectNames.add(s.getName());
        }
        if (subjectNames.isEmpty()) {
            subjectNames.add("General");
            subjectNames.add("Java Programming");
            subjectNames.add("DBMS");
            subjectNames.add("Mobile Computing");
        }
        ArrayAdapter<String> subAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, subjectNames);
        spinnerSubject.setAdapter(subAdapter);

        // Load Priorities into Spinner
        String[] priorities = {"High", "Medium", "Low"};
        ArrayAdapter<String> prioAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, priorities);
        spinnerPriority.setAdapter(prioAdapter);

        // Edit Mode Setup
        if (getIntent().getBooleanExtra("IS_EDIT", false)) {
            isEdit = true;
            editId = getIntent().getIntExtra("ID", -1);
            etTitle.setText(getIntent().getStringExtra("TITLE"));
            selectedDate = getIntent().getStringExtra("DUE_DATE");
            tvSelectedDate.setText("Due Date: " + selectedDate);
            tvFormHeader.setText("Edit Assignment");
            btnSave.setText("Update Assignment");

            String oldSub = getIntent().getStringExtra("SUBJECT");
            int subPos = subAdapter.getPosition(oldSub);
            if (subPos >= 0) spinnerSubject.setSelection(subPos);

            String oldPrio = getIntent().getStringExtra("PRIORITY");
            int prioPos = prioAdapter.getPosition(oldPrio);
            if (prioPos >= 0) spinnerPriority.setSelection(prioPos);
        }

        btnPickDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            DatePickerDialog dialog = new DatePickerDialog(this, (view, y, m, d) -> {
                selectedYear = y;
                selectedMonth = m;
                selectedDay = d;
                selectedDate = d + "/" + (m + 1) + "/" + y;
                tvSelectedDate.setText("Due Date: " + selectedDate);
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
            dialog.show();
        });

        btnSave.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String subject = spinnerSubject.getSelectedItem().toString();
            String priority = spinnerPriority.getSelectedItem().toString();

            if (title.isEmpty() || selectedDate.isEmpty()) {
                Toast.makeText(this, "Please enter title and due date", Toast.LENGTH_SHORT).show();
                return;
            }

            if (isEdit) {
                dbHelper.updateAssignment(editId, title, subject, selectedDate, priority);
                Toast.makeText(this, "Assignment Updated!", Toast.LENGTH_SHORT).show();
            } else {
                dbHelper.insertAssignment(new Assignment(title, subject, selectedDate, 0, priority));

                // Selected Due Date ke din subah 9:00 AM ka time set karein
                Calendar notifyCal = Calendar.getInstance();
                notifyCal.set(Calendar.YEAR, selectedYear);
                notifyCal.set(Calendar.MONTH, selectedMonth);
                notifyCal.set(Calendar.DAY_OF_MONTH, selectedDay);
                notifyCal.set(Calendar.HOUR_OF_DAY, 9);
                notifyCal.set(Calendar.MINUTE, 0);
                notifyCal.set(Calendar.SECOND, 0);

                long triggerTime = notifyCal.getTimeInMillis();

                // Agar aaj ki date chuni hai aur 9 AM nikal chuka hai, to 10 second baad alert bhejein
                if (triggerTime <= System.currentTimeMillis()) {
                    triggerTime = System.currentTimeMillis() + 10000;
                }

                scheduleNotification(title, subject, selectedDate, triggerTime);
                Toast.makeText(this, "Assignment Saved! Reminder set.", Toast.LENGTH_SHORT).show();
            }
            finish();
        });
    }

    private void scheduleNotification(String title, String subject, String dueDate, long triggerTimeMillis) {
        Intent intent = new Intent(this, ReminderReceiver.class);
        intent.putExtra("TITLE", title);
        intent.putExtra("SUBJECT", subject);
        intent.putExtra("DUE_DATE", dueDate);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                (int) System.currentTimeMillis(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTimeMillis, pendingIntent);
        }
    }
}