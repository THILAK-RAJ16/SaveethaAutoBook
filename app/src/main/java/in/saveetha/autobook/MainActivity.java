package in.saveetha.autobook;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.UUID;

public class MainActivity extends Activity {
    LinearLayout root, queue; List<Booking> items;
    @Override public void onCreate(Bundle b) { super.onCreate(b); items=BookingStore.all(this); build(); }
    void requestNotifications(){ if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},9); }
    @Override protected void onResume(){ super.onResume(); items=BookingStore.all(this); render(); }
    void requestExactAlarm(){
        if(Build.VERSION.SDK_INT>=31){ android.app.AlarmManager am=(android.app.AlarmManager)getSystemService(ALARM_SERVICE);
            if(am!=null && !am.canScheduleExactAlarms()) startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:"+getPackageName()))); }
    }
    TextView text(String s,int size){ TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(0xff202629); t.setPadding(0,8,0,8); return t; }
    Button button(String s){ Button b=new Button(this); b.setText(s); return b; }
    void build(){
        ScrollView sc=new ScrollView(this); root=new LinearLayout(this); root.setOrientation(1); root.setPadding(28,24,28,24); sc.addView(root); setContentView(sc);
        root.addView(text("Scheduled events",26));
        Button add=button("+ Add event manually"); add.setOnClickListener(v->addDialog()); root.addView(add);
        queue=new LinearLayout(this); queue.setOrientation(1); root.addView(queue); render();
        if(CredStore.has(this)){ Button forget=button("Forget saved login"); forget.setOnClickListener(v->{ CredStore.clear(this); Toast.makeText(this,"Saved login deleted",Toast.LENGTH_SHORT).show(); forget.setVisibility(View.GONE); }); root.addView(forget); }
    }
    void addDialog(){
        LinearLayout form=new LinearLayout(this); form.setPadding(8,4,8,4); form.setOrientation(1);
        EditText title=new EditText(this); title.setHint("Event title"); form.addView(title);
        EditText hall=new EditText(this); hall.setHint("Hall / venue number"); form.addView(hall);
        EditText date=new EditText(this); date.setHint("Opening date (YYYY-MM-DD)"); date.setInputType(InputType.TYPE_CLASS_DATETIME); form.addView(date);
        EditText time=new EditText(this); time.setHint("Opening time (HH:MM, 24-hour)"); form.addView(time);
        EditText purpose=new EditText(this); purpose.setText("."); purpose.setHint("Waitlist purpose"); form.addView(purpose);
        CheckBox auto=new CheckBox(this); auto.setText("Book automatically (otherwise just remind me)"); auto.setChecked(true); form.addView(auto);
        new AlertDialog.Builder(this).setTitle("Schedule event").setView(form).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{
            try { String t=title.getText().toString().trim(), h=hall.getText().toString().trim(); LocalDateTime.parse(date.getText().toString().trim()+"T"+time.getText().toString().trim());
                if(t.isEmpty()||h.isEmpty()) throw new Exception();
                Booking b=new Booking(UUID.randomUUID().toString(),t,h,date.getText().toString().trim()+"T"+time.getText().toString().trim(),purpose.getText().toString()); b.auto=auto.isChecked();
                items.add(b); BookingStore.save(this,items); AlarmUtil.schedule(this,b); render();
            } catch(Exception e){ new AlertDialog.Builder(this).setMessage("Check all fields. Date must be YYYY-MM-DD and time HH:MM (24-hour). ").setPositiveButton("OK",null).show(); }
        }).show();
    }
    void render(){ if(queue==null)return; queue.removeAllViews(); if(items.isEmpty())queue.addView(text("No events scheduled yet.",14));
        for(Booking b:new ArrayList<>(items)){ LinearLayout card=new LinearLayout(this); card.setOrientation(1); card.setPadding(16,12,16,12); card.setBackgroundColor(0xfff1f4f8);
            card.addView(text(b.title,18)); card.addView(text("Hall "+b.hall+" · "+b.openAt.replace('T',' '),14)); card.addView(text("Waitlist purpose: "+b.purpose+" · "+(b.auto?"AUTO-BOOK":"reminder only"),13));
            Button test=button("Test now (runs the automation immediately)"); test.setOnClickListener(v->{ AlarmUtil.runNow(this,b); Toast.makeText(this,"Started - watch for the result notification",Toast.LENGTH_LONG).show(); }); card.addView(test);
            Button del=button("Remove schedule"); del.setOnClickListener(v->{AlarmUtil.cancel(this,b); items.remove(b); BookingStore.save(this,items); render();}); card.addView(del); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,8,0,8); queue.addView(card,lp);
        }
    }
}
