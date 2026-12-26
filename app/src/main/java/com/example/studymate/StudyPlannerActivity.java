package com.example.studymate;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.studymate.adapters.StudyPlannerAdapter;
import com.example.studymate.database.DatabaseHelper;
import com.example.studymate.models.StudyTask;
import java.util.Locale;

public class StudyPlannerActivity extends AppCompatActivity {

    private static final long START_TIME_IN_MILLIS = 1500000; // 25 minutes

    private EditText etPlanSubject, etPlanTopic, etPlanTime;
    private Button btnAddSchedule;
    private RecyclerView rvStudyPlanner;
    private DatabaseHelper dbHelper;

    // Pomodoro Timer Variables
    private TextView tvTimer;
    private Button btnStartPause, btnReset;
    private CountDownTimer countDownTimer;
    private boolean isTimerRunning = false;
    private long timeLeftInMillis = START_TIME_IN_MILLIS;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_study_planner);

        dbHelper = new DatabaseHelper(this);
        etPlanSubject = findViewById(R.id.etPlanSubject);
        etPlanTopic = findViewById(R.id.etPlanTopic);
        etPlanTime = findViewById(R.id.etPlanTime);
        btnAddSchedule = findViewById(R.id.btnAddSchedule);
        rvStudyPlanner = findViewById(R.id.rvStudyPlanner);

        // Pomodoro Timer Setup
        tvTimer = findViewById(R.id.tvTimer);
        btnStartPause = findViewById(R.id.btnStartPause);
        btnReset = findViewById(R.id.btnReset);

        btnStartPause.setOnClickListener(v -> {
            if (isTimerRunning) {
                pauseTimer();
            } else {
                startTimer();
            }
        });

        btnReset.setOnClickListener(v -> resetTimer());
        updateCountDownText();

        rvStudyPlanner.setLayoutManager(new LinearLayoutManager(this));
        loadSchedule();

        btnAddSchedule.setOnClickListener(v -> {
            String sub = etPlanSubject.getText().toString().trim();
            String topic = etPlanTopic.getText().toString().trim();
            String time = etPlanTime.getText().toString().trim();

            if (sub.isEmpty() || topic.isEmpty() || time.isEmpty()) {
                Toast.makeText(this, "Fill all schedule fields", Toast.LENGTH_SHORT).show();
                return;
            }

            dbHelper.insertStudyTask(new StudyTask(sub, topic, time));
            etPlanSubject.setText("");
            etPlanTopic.setText("");
            etPlanTime.setText("");
            loadSchedule();
            Toast.makeText(this, "Schedule Added!", Toast.LENGTH_SHORT).show();
        });
    }

    private void loadSchedule() {
        rvStudyPlanner.setAdapter(new StudyPlannerAdapter(this, dbHelper.getAllStudyTasks()));
    }

    private void startTimer() {
        countDownTimer = new CountDownTimer(timeLeftInMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                timeLeftInMillis = millisUntilFinished;
                updateCountDownText();
            }

            @Override
            public void onFinish() {
                isTimerRunning = false;
                btnStartPause.setText("Start");
                Toast.makeText(StudyPlannerActivity.this, "Focus session complete! Take a 5-min break.", Toast.LENGTH_LONG).show();
            }
        }.start();

        isTimerRunning = true;
        btnStartPause.setText("Pause");
    }

    private void pauseTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        isTimerRunning = false;
        btnStartPause.setText("Start");
    }

    private void resetTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        isTimerRunning = false;
        timeLeftInMillis = START_TIME_IN_MILLIS;
        updateCountDownText();
        btnStartPause.setText("Start");
    }

    private void updateCountDownText() {
        int minutes = (int) (timeLeftInMillis / 1000) / 60;
        int seconds = (int) (timeLeftInMillis / 1000) % 60;
        String timeFormatted = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
        tvTimer.setText(timeFormatted);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
}