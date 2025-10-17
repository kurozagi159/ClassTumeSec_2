package com.example.myproj3k;

// Import ที่จำเป็นทั้งหมด
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity1 extends AppCompatActivity {

    private static final String TAG = "MainActivity1";

    // Views
    private TextView realTimeClockTextView, dateTextView;
    private TextView scheduleTimeMorning, scheduleSubjectMorning, scheduleRoomMorning;
    private TextView scheduleTimeAfternoon, scheduleSubjectAfternoon, scheduleRoomAfternoon;
    private TextView dressCodeText;
    private ImageView dressCodeImage;
    private TextView countDownMorning, countDownAfternoon;

    // Handlers
    private final Handler handlerClock = new Handler(Looper.getMainLooper());
    private final Handler handlerCountdown = new Handler(Looper.getMainLooper());

    // Firebase
    private DatabaseReference databaseReference;

    // ตัวแปรสำหรับเก็บเวลาเป้าหมาย
    private Calendar targetCalendarMorning;
    private Calendar targetCalendarAfternoon;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main1);
        Log.d(TAG, "onCreate: Activity is being created.");

        initializeViews();
        startClock();
        setupFirebaseListener();
        startCountdownUpdater();
    }

    private void initializeViews() {
        Log.d(TAG, "initializeViews: Linking UI components.");
        realTimeClockTextView = findViewById(R.id.real_time_clock);
        dateTextView = findViewById(R.id.date_text_view);

        scheduleTimeMorning = findViewById(R.id.schedule_time_morning);
        scheduleSubjectMorning = findViewById(R.id.schedule_subject_morning);
        scheduleRoomMorning = findViewById(R.id.schedule_room_morning);
        countDownMorning = findViewById(R.id.count_down_morning);

        scheduleTimeAfternoon = findViewById(R.id.schedule_time_afternoon);
        scheduleSubjectAfternoon = findViewById(R.id.schedule_subject_afternoon);
        scheduleRoomAfternoon = findViewById(R.id.schedule_room_afternoon);
        countDownAfternoon = findViewById(R.id.count_down_afternoon);

        dressCodeText = findViewById(R.id.dress_code_text);
        dressCodeImage = findViewById(R.id.dress_code_image);
    }

    private void startClock() {
        handlerClock.post(new Runnable() {
            @Override
            public void run() {
                SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
                if (realTimeClockTextView != null) {
                    realTimeClockTextView.setText(sdf.format(new Date()));
                }
                handlerClock.postDelayed(this, 1000);
            }
        });
    }

    private void setupFirebaseListener() {
        databaseReference = FirebaseDatabase.getInstance().getReference("schedules");
        Log.d(TAG, "setupFirebaseListener: Database reference created for 'schedules'.");
        Calendar calendar = Calendar.getInstance();
        String today = calendar.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.ENGLISH).toUpperCase();
        Toast.makeText(this, "Key ที่จะใช้: " + today, Toast.LENGTH_LONG).show();
        Log.d(TAG, "Attempting to fetch data for key: " + today);
        databaseReference.child(today).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    Toast.makeText(MainActivity1.this, "สำเร็จ! พบข้อมูลของ " + today, Toast.LENGTH_SHORT).show();
                    Log.d(TAG, "onDataChange: Data exists for " + today + ". Updating UI.");
                    updateUiWithData(dataSnapshot);
                } else {
                    Toast.makeText(MainActivity1.this, "ไม่พบข้อมูลสำหรับ " + today + ", กำลังหาค่า Default", Toast.LENGTH_SHORT).show();
                    Log.w(TAG, "onDataChange: No data found for " + today + ". Fetching default data.");
                    fetchDefaultData();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(MainActivity1.this, "Firebase Error: " + databaseError.getMessage(), Toast.LENGTH_LONG).show();
                Log.e(TAG, "onCancelled: " + databaseError.getMessage());
            }
        });
        SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE ที่ dd MMMM yyyy", new Locale("th", "TH"));
        dateTextView.setText(dateFormat.format(calendar.getTime()));
    }

    private void fetchDefaultData() {
        databaseReference.child("DEFAULT").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    Log.d(TAG, "fetchDefaultData: Default data found. Updating UI.");
                    updateUiWithData(dataSnapshot);
                } else {
                    Log.e(TAG, "fetchDefaultData: CRITICAL - Default data not found in database!");
                    Toast.makeText(MainActivity1.this, "ไม่พบข้อมูล Default", Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "fetchDefaultData: onCancelled: " + error.getMessage());
                Toast.makeText(MainActivity1.this, "Failed to load default data.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateUiWithData(DataSnapshot dataSnapshot) {
        Log.d(TAG, "updateUiWithData: Starting to populate views.");

        // ★★★ โค้ดใหม่: ล้างการแจ้งเตือนเก่าที่อาจตั้งไว้ก่อนหน้านี้ ★★★
        cancelAllScheduledNotifications();

        // --- ตั้งค่าข้อมูลคาบเช้า ---
        String timeM = dataSnapshot.child("morning/time").getValue(String.class);
        String subjectM = dataSnapshot.child("morning/subject").getValue(String.class);
        String roomM = dataSnapshot.child("morning/room").getValue(String.class);
        scheduleTimeMorning.setText(timeM != null ? timeM : "");
        scheduleSubjectMorning.setText(subjectM != null && !subjectM.isEmpty() ? subjectM : "ไม่มีเรียน");
        scheduleRoomMorning.setText(roomM != null ? roomM : "");

        // --- ตั้งค่าข้อมูลคาบบ่าย ---
        String timeA = dataSnapshot.child("afternoon/time").getValue(String.class);
        String subjectA = dataSnapshot.child("afternoon/subject").getValue(String.class);
        String roomA = dataSnapshot.child("afternoon/room").getValue(String.class);
        scheduleTimeAfternoon.setText(timeA != null ? timeA : "");
        scheduleSubjectAfternoon.setText(subjectA != null && !subjectA.isEmpty() ? subjectA : "ไม่มีเรียน");
        scheduleRoomAfternoon.setText(roomA != null ? roomA : "");

        // --- ตั้งค่าข้อมูลการแต่งกาย ---
        String dress = dataSnapshot.child("dress").getValue(String.class);
        if (dress == null || dress.isEmpty()) {
            // ถ้าเป็น null หรือ "" (ค่าว่าง)
            dressCodeText.setText("ชุดไปรเวท"); // กำหนดข้อความเป็น "ชุดไปรเวท"
            dressCodeImage.setImageResource(R.drawable.uniform_private); // ตั้งรูปเป็น uniform_private
        } else {
            // ถ้า dress มีข้อความอยู่ ให้ทำงานตามปกติ
            dressCodeText.setText(dress); // แสดงข้อความที่ได้จาก Firebase

            if (dress.contains("ช็อปเทา")) {
                dressCodeImage.setImageResource(R.drawable.uniform_shop);
            } else if (dress.contains("ชุดเชิ้ตแดง")) {
                dressCodeImage.setImageResource(R.drawable.uniform_redshirt);
            } else if (dress.contains("ชุดเฟรชชี้เขียว")) {
                dressCodeImage.setImageResource(R.drawable.uniform_greenfresh);
            } else if (dress.contains("ชุดแดงคณะ")) {
                dressCodeImage.setImageResource(R.drawable.uniform_redfresh);
            } else if (dress.contains("ชุดนักศึกษา")) {
                dressCodeImage.setImageResource(R.drawable.uniform_student);
            } else if (dress.contains("ไปรเวท") || dress.contains("ส่วนตัว") || dress.contains("ลำลอง")) {
                dressCodeImage.setImageResource(R.drawable.uniform_private);
            } else {
                // กรณีอื่นๆ ที่มีข้อความแต่ไม่ตรงเงื่อนไข
                dressCodeImage.setImageResource(R.drawable.uniform_private);
            }
        }
// --- ★★★ สิ้นสุดการแก้ไข ★★★ ---

        // --- ส่วนสำคัญ: ดึงเวลาเป้าหมายสำหรับ Countdown และตั้งเวลาปลุก ---
        targetCalendarMorning = null;
        targetCalendarAfternoon = null;
        countDownMorning.setVisibility(View.GONE);
        countDownAfternoon.setVisibility(View.GONE);

        if (subjectM != null && !subjectM.isEmpty() && !subjectM.equalsIgnoreCase("N/A")) {
            // ถ้ามีวิชาเรียน จึงค่อยเข้าไปดูเวลาเป้าหมาย
            if (dataSnapshot.child("morning/targetHour").exists() && dataSnapshot.child("morning/targetMinute").exists()) {
                // ดึงข้อมูลเป็น Object เพื่อความปลอดภัย
                Object hourObj = dataSnapshot.child("morning/targetHour").getValue();
                Object minuteObj = dataSnapshot.child("morning/targetMinute").getValue();

                if (hourObj != null && minuteObj != null) {
                    try {
                        long hour = Long.parseLong(hourObj.toString());
                        long minute = Long.parseLong(minuteObj.toString());

                        targetCalendarMorning = Calendar.getInstance();
                        targetCalendarMorning.set(Calendar.HOUR_OF_DAY, (int) hour);
                        targetCalendarMorning.set(Calendar.MINUTE, (int) minute);
                        targetCalendarMorning.set(Calendar.SECOND, 0);

                        // ตั้งการแจ้งเตือนเมื่อมีวิชาเรียนเท่านั้น
                        scheduleNotification(targetCalendarMorning, 101, "ใกล้ถึงเวลาเรียน", subjectM + " ในอีก 30 นาที", 30);
                    } catch (NumberFormatException e) {
                        Log.e(TAG, "Failed to parse targetHour/Minute for morning", e);
                    }
                }
            }
        }

        // --- ตรวจสอบและตั้งค่าคาบบ่าย ---
        // ตรวจสอบว่า "ชื่อวิชา" มีอยู่จริง และไม่ใช่ "N/A"
        if (subjectA != null && !subjectA.isEmpty() && !subjectA.equalsIgnoreCase("N/A")) {
            // ถ้ามีวิชาเรียน จึงค่อยเข้าไปดูเวลาเป้าหมาย
            if (dataSnapshot.child("afternoon/targetHour").exists() && dataSnapshot.child("afternoon/targetMinute").exists()) {
                Object hourObj = dataSnapshot.child("afternoon/targetHour").getValue();
                Object minuteObj = dataSnapshot.child("afternoon/targetMinute").getValue();

                if (hourObj != null && minuteObj != null) {
                    try {
                        long hour = Long.parseLong(hourObj.toString());
                        long minute = Long.parseLong(minuteObj.toString());

                        targetCalendarAfternoon = Calendar.getInstance();
                        targetCalendarAfternoon.set(Calendar.HOUR_OF_DAY, (int) hour);
                        targetCalendarAfternoon.set(Calendar.MINUTE, (int) minute);
                        targetCalendarAfternoon.set(Calendar.SECOND, 0);

                        // ตั้งการแจ้งเตือนเมื่อมีวิชาเรียนเท่านั้น
                        scheduleNotification(targetCalendarAfternoon, 102, "ใกล้ถึงเวลาเรียน", subjectA + " ในอีก 30 นาที", 30);
                    } catch (NumberFormatException e) {
                        Log.e(TAG, "Failed to parse targetHour/Minute for afternoon", e);
                    }
                }
            }
        }

        Log.d(TAG, "updateUiWithData: UI population complete.");
    }

    private void startCountdownUpdater() {
        handlerCountdown.post(new Runnable() {
            @Override
            public void run() {
                updateCountdownForPeriod(targetCalendarMorning, countDownMorning, 12);
                updateCountdownForPeriod(targetCalendarAfternoon, countDownAfternoon, 17);
                handlerCountdown.postDelayed(this, 1000);
            }
        });
    }

    private void updateCountdownForPeriod(Calendar targetCalendar, TextView countdownView, int endHour) {
        if (targetCalendar == null || countdownView == null) {
            if(countdownView != null) countdownView.setVisibility(View.GONE);
            return;
        }

        Calendar now = Calendar.getInstance();
        long diffInMillis = targetCalendar.getTimeInMillis() - now.getTimeInMillis();
        int currentHour = now.get(Calendar.HOUR_OF_DAY);

        if (diffInMillis > 0) {
            countdownView.setVisibility(View.VISIBLE);
            long hours = diffInMillis / (60 * 60 * 1000);
            long minutes = (diffInMillis % (60 * 60 * 1000)) / (60 * 1000);
            long seconds = (diffInMillis % (60 * 1000)) / 1000;
            countdownView.setText(String.format(Locale.getDefault(), "เหลืออีก %02d:%02d:%02d", hours, minutes, seconds));
        } else if (currentHour < endHour) {
            countdownView.setVisibility(View.VISIBLE);
            countdownView.setText("กำลังเรียน...");
        } else {
            countdownView.setVisibility(View.GONE);
        }
    }


    // --- ★★★ เมธอดใหม่ทั้งหมดสำหรับระบบตั้งเวลาแจ้งเตือน ★★★ ---

    /**
     * ตั้งเวลาแจ้งเตือนล่วงหน้าโดยใช้ AlarmManager
     * @param targetTime เวลาเริ่มเรียน
     * @param notificationId ID ของการแจ้งเตือน (ต้องไม่ซ้ำกัน)
     * @param title หัวข้อการแจ้งเตือน
     * @param content เนื้อหาการแจ้งเตือน
     * @param minutesBefore นาทีที่ต้องการให้แจ้งเตือนล่วงหน้า
     */
    private void scheduleNotification(Calendar targetTime, int notificationId, String title, String content, int minutesBefore) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, NotificationReceiver.class);
        intent.putExtra(NotificationReceiver.NOTIFICATION_TITLE, title);
        intent.putExtra(NotificationReceiver.NOTIFICATION_CONTENT, content);
        intent.putExtra(NotificationReceiver.NOTIFICATION_ID, notificationId);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // คำนวณเวลาที่จะปลุก (เวลาเรียน - นาทีที่ตั้งไว้)
        long triggerAtMillis = targetTime.getTimeInMillis() - (minutesBefore * 60 * 1000);

        // ตรวจสอบว่าเวลาที่จะปลุกผ่านไปแล้วหรือยัง
        if (System.currentTimeMillis() < triggerAtMillis) {
            try {
                // ใช้ setExactAndAllowWhileIdle เพื่อให้แม่นยำแม้เครื่องจะอยู่ในโหมดประหยัดพลังงาน
                if (alarmManager != null) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
                    Log.d(TAG, "scheduleNotification: Alarm set for '" + title + "' at " + new Date(triggerAtMillis).toString());
                }
            } catch (SecurityException se) {
                // จัดการกรณีที่ไม่มี Permission (เช่นบน Android 14 User อาจจะปิดใน Settings)
                Log.e(TAG, "SecurityException: Lacking SCHEDULE_EXACT_ALARM permission.", se);
                Toast.makeText(this, "ไม่สามารถตั้งเวลาแจ้งเตือนได้ กรุณาให้สิทธิ์ใน Settings", Toast.LENGTH_LONG).show();
            }
        } else {
            Log.d(TAG, "scheduleNotification: Alarm time for '" + title + "' has already passed. Not setting alarm.");
        }
    }

    /**
     * ยกเลิกการแจ้งเตือนทั้งหมดที่เคยตั้งค่าไว้
     * เราเรียกใช้เมธอดนี้เพื่อป้องกันการแจ้งเตือนซ้ำซ้อนเมื่อข้อมูลมีการเปลี่ยนแปลง
     */
    private void cancelAllScheduledNotifications() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Log.d(TAG, "cancelAllScheduledNotifications: Canceling any previously set alarms.");

        // ยกเลิกของคาบเช้า (ID 101)
        Intent intentMorning = new Intent(this, NotificationReceiver.class);
        PendingIntent pendingIntentMorning = PendingIntent.getBroadcast(this, 101, intentMorning, PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pendingIntentMorning != null) {
            alarmManager.cancel(pendingIntentMorning);
            pendingIntentMorning.cancel();
            Log.d(TAG, "cancelAllScheduledNotifications: Canceled morning notification.");
        }

        // ยกเลิกของคาบบ่าย (ID 102)
        Intent intentAfternoon = new Intent(this, NotificationReceiver.class);
        PendingIntent pendingIntentAfternoon = PendingIntent.getBroadcast(this, 102, intentAfternoon, PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pendingIntentAfternoon != null) {
            alarmManager.cancel(pendingIntentAfternoon);
            pendingIntentAfternoon.cancel();
            Log.d(TAG, "cancelAllScheduledNotifications: Canceled afternoon notification.");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "onDestroy: Activity is being destroyed. Removing callbacks.");
        // หยุดการทำงานของ Handler ทั้งหมดเพื่อป้องกัน Memory Leak
        handlerClock.removeCallbacksAndMessages(null);
        handlerCountdown.removeCallbacksAndMessages(null);
    }
}
