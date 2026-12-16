package com.exampulse.app;

import android.app.*;
import android.os.*;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private static final long READ_MS=15*60*1000L, WRITE_MS=3*60*60*1000L;
    private static final String[] SUBJECTS={"Physics","Chemistry","Computer Science","English","Mathematics"};
    private static final int[] MAX={70,70,70,80,80};
    private LinearLayout root, timerCard, statsRow, historyList;
    private TextView phaseText, timeText, hintText, statusText, completedText, avgText, subjectSummary;
    private Spinner subjectSpinner;
    private Button startButton, themeButton;
    private Handler handler=new Handler();
    private DB db;
    private SharedPreferences prefs;
    private ToneGenerator tone;
    private boolean dark=true, running=false;
    private String phase="idle", activeSubject="Physics";
    private long phaseEnd=0, examStart=0, readingElapsed=0;

    @Override public void onCreate(Bundle b){super.onCreate(b);
        prefs=getSharedPreferences("exampulse",MODE_PRIVATE); dark=prefs.getBoolean("dark",true);
        db=new DB(this); tone=new ToneGenerator(AudioManager.STREAM_ALARM,85);
        restoreTimer(); buildUI(); tick();
    }
    private int bg(){return dark?Color.rgb(13,20,34):Color.rgb(245,247,251);} 
    private int panel(){return dark?Color.rgb(24,35,54):Color.WHITE;}
    private int fg(){return dark?Color.WHITE:Color.rgb(25,35,52);} 
    private int muted(){return dark?Color.rgb(164,179,201):Color.rgb(103,116,137);} 
    private int accent(){return dark?Color.rgb(64,165,255):Color.rgb(39,112,232);} 
    private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
    private TextView text(String s,int size,boolean bold,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void pad(View v,int a){v.setPadding(a,a,a,a);} 
    private void buildUI(){
        root=col();root.setBackgroundColor(bg()); ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(root);setContentView(scroll);
        LinearLayout header=row();header.setPadding(22,22,22,12);root.addView(header);
        LinearLayout brand=col();brand.addView(text("EXAMPULSE",22,true,fg()));brand.addView(text("Your exam. Your pace. Your progress.",12,false,muted()));header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        themeButton=new Button(this);themeButton.setText(dark?"☀":"☾");themeButton.setTextSize(18);themeButton.setTextColor(fg());themeButton.setBackground(shape(panel(),50));header.addView(themeButton);themeButton.setOnClickListener(v->{dark=!dark;prefs.edit().putBoolean("dark",dark).apply();buildUI();tick();});

        timerCard=col();timerCard.setPadding(22,20,22,20);timerCard.setBackground(shape(panel(),28));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.setMargins(16,8,16,14);root.addView(timerCard,cp);
        timerCard.addView(text("EXAM SESSION",11,true,muted()));
        phaseText=text("READY TO BEGIN",13,true,accent());phaseText.setGravity(Gravity.CENTER);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=22;timerCard.addView(phaseText,p);
        timeText=text("03:00:00",48,true,fg());timeText.setGravity(Gravity.CENTER);timeText.setOnClickListener(v->{if(running && "writing".equals(phase))finishExam();});timerCard.addView(timeText);
        hintText=text("Choose a subject, then start your exam",12,false,muted());hintText.setGravity(Gravity.CENTER);timerCard.addView(hintText);
        subjectSpinner=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,SUBJECTS);subjectSpinner.setAdapter(adapter);subjectSpinner.setSelection(indexOf(activeSubject));LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,48);sp.topMargin=22;timerCard.addView(subjectSpinner,sp);subjectSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> a){} public void onItemSelected(android.widget.AdapterView<?> a,View v,int pos,long id){if(!running)activeSubject=SUBJECTS[pos];}});
        startButton=new Button(this);startButton.setText("START EXAM  ▶");startButton.setTextColor(Color.WHITE);startButton.setTextSize(15);startButton.setTypeface(null,Typeface.BOLD);startButton.setBackground(shape(accent(),18));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,58);bp.topMargin=18;timerCard.addView(startButton,bp);startButton.setOnClickListener(v->{if(!running)startExam();else if("writing".equals(phase))finishExam();});
        statusText=text("15 min reading  •  3 hr writing",12,false,muted());statusText.setGravity(Gravity.CENTER);LinearLayout.LayoutParams st=new LinearLayout.LayoutParams(-1,-2);st.topMargin=12;timerCard.addView(statusText,st);

        LinearLayout section=row();section.setPadding(20,8,20,8);root.addView(section);section.addView(text("YOUR PERFORMANCE",16,true,fg()));
        LinearLayout stats=row();stats.setPadding(16,4,16,8);root.addView(stats);statsRow=stats;
        addStat(stats,String.valueOf(db.total()),"PAPERS DONE");addStat(stats,db.averagePercent()+"%","AVG. SCORE");
        TextView subhead=text("SUBJECT BREAKDOWN",14,true,fg());subhead.setPadding(20,12,20,8);root.addView(subhead);
        LinearLayout subjectBox=col();subjectBox.setPadding(16,8,16,8);subjectBox.setBackground(shape(panel(),20));LinearLayout.LayoutParams sbp=new LinearLayout.LayoutParams(-1,-2);sbp.setMargins(16,0,16,14);root.addView(subjectBox,sbp);
        for(int i=0;i<SUBJECTS.length;i++){final int k=i;LinearLayout r=row();r.setPadding(4,10,4,10);LinearLayout left=col();left.addView(text(SUBJECTS[i],14,true,fg()));left.addView(text("Maximum "+MAX[i]+" marks",11,false,muted()));r.addView(left,new LinearLayout.LayoutParams(0,-2,1));TextView val=text(db.count(SUBJECTS[i])+" papers",12,true,accent());r.addView(val);subjectBox.addView(r);if(i<4){View line=new View(this);line.setBackgroundColor(dark?Color.rgb(49,63,84):Color.rgb(232,236,243));subjectBox.addView(line,new LinearLayout.LayoutParams(-1,1));}}
        TextView hist=text("RECENT EXAMS",14,true,fg());hist.setPadding(20,6,20,8);root.addView(hist);
        historyList=col();historyList.setPadding(16,8,16,24);root.addView(historyList);refreshHistory();
        TextView foot=text("Stored only on this phone • Works offline",11,false,muted());foot.setGravity(Gravity.CENTER);foot.setPadding(8,12,8,24);root.addView(foot);
    }
    private int indexOf(String s){for(int i=0;i<SUBJECTS.length;i++)if(SUBJECTS[i].equals(s))return i;return 0;}
    private void addStat(LinearLayout parent,String value,String label){LinearLayout box=col();box.setPadding(16,14,16,14);box.setBackground(shape(panel(),18));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(4,4,4,4);parent.addView(box,lp);box.addView(text(value,24,true,fg()));box.addView(text(label,10,true,muted()));}
    private void restoreTimer(){running=prefs.getBoolean("running",false);phase=prefs.getString("phase","idle");phaseEnd=prefs.getLong("phaseEnd",0);examStart=prefs.getLong("examStart",0);readingElapsed=prefs.getLong("readingElapsed",0);activeSubject=prefs.getString("subject","Physics");if(running&&phaseEnd<=System.currentTimeMillis()){if("reading".equals(phase)){beginWriting();}else if("writing".equals(phase)){finishExam();}}}
    private void saveTimer(){prefs.edit().putBoolean("running",running).putString("phase",phase).putLong("phaseEnd",phaseEnd).putLong("examStart",examStart).putLong("readingElapsed",readingElapsed).putString("subject",activeSubject).apply();}
    private void startExam(){activeSubject=SUBJECTS[subjectSpinner.getSelectedItemPosition()];examStart=System.currentTimeMillis();phase="reading";phaseEnd=examStart+READ_MS;running=true;readingElapsed=0;saveTimer();subjectSpinner.setEnabled(false);startButton.setText("READING IN PROGRESS");tick();}
    private void beginWriting(){if(!running)return;readingElapsed=READ_MS;phase="writing";phaseEnd=System.currentTimeMillis()+WRITE_MS;saveTimer();tone.startTone(ToneGenerator.TONE_PROP_BEEP,900);try{((android.os.Vibrator)getSystemService(VIBRATOR_SERVICE)).vibrate(250);}catch(Exception ignored){};}
    private void finishExam(){if(!running)return;long now=System.currentTimeMillis();long elapsed=Math.min(WRITE_MS,Math.max(0,now-(phaseEnd-WRITE_MS)));running=false;phase="idle";saveTimer();tone.startTone(ToneGenerator.TONE_PROP_ACK,400);showMarksDialog(elapsed);}
    private void showMarksDialog(long writingMs){final EditText input=new EditText(this);input.setInputType( android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);input.setHint("Marks obtained");new AlertDialog.Builder(this).setTitle("Paper completed: "+activeSubject).setMessage("Enter your marks obtained (out of "+MAX[indexOf(activeSubject)]+").\nWriting time: "+fmt(writingMs)).setView(input).setCancelable(false).setPositiveButton("SAVE RESULT",(d,w)->{String s=input.getText().toString().trim();if(s.isEmpty()){Toast.makeText(this,"No marks entered. Result not saved.",Toast.LENGTH_LONG).show();}else{try{double marks=Double.parseDouble(s);int max=MAX[indexOf(activeSubject)];if(marks<0||marks>max)throw new Exception();db.insert(activeSubject,marks,max,writingMs,System.currentTimeMillis());Toast.makeText(this,"Exam result saved",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,"Enter a valid mark from 0 to "+MAX[indexOf(activeSubject)],Toast.LENGTH_LONG).show();}}buildUI();}).setNegativeButton("DISCARD RESULT",(d,w)->buildUI()).show();}
    private String fmt(long ms){long sec=Math.max(0,ms/1000);return String.format(Locale.getDefault(),"%02d:%02d:%02d",sec/3600,(sec%3600)/60,sec%60);}
    private void tick(){if(!running)return;long remain=Math.max(0,phaseEnd-System.currentTimeMillis());if(remain==0){if("reading".equals(phase)){beginWriting();}else{finishExam();return;}}if(timeText!=null){timeText.setText(fmt(Math.max(0,phaseEnd-System.currentTimeMillis())));phaseText.setText("reading".equals(phase)?"READING TIME":"WRITING TIME");hintText.setText("".equals(phase)?"":"reading".equals(phase)?"Writing timer starts automatically after the bell":"Tap the timer to finish and record your paper");startButton.setText("writing".equals(phase)?"FINISH EXAM  ■":"READING IN PROGRESS");startButton.setEnabled("writing".equals(phase));startButton.setAlpha("writing".equals(phase)?1f:.65f);statusText.setText("reading".equals(phase)?"Reading period • 15 minutes":"Writing period • 3 hours maximum");}handler.postDelayed(this::tick,250);}
    @Override protected void onResume(){super.onResume();if(running){handler.removeCallbacksAndMessages(null);tick();}}
    @Override protected void onPause(){super.onPause();handler.removeCallbacksAndMessages(null);}
    private void refreshHistory(){if(historyList==null)return;historyList.removeAllViews();Cursor c=db.recent();if(c.getCount()==0){TextView empty=text("No completed exams yet. Your results will appear here.",12,false,muted());empty.setPadding(8,12,8,12);historyList.addView(empty);}else{while(c.moveToNext()){String subject=c.getString(1);double marks=c.getDouble(2);int max=c.getInt(3);long duration=c.getLong(4);long date=c.getLong(5);LinearLayout card=row();card.setPadding(14,12,14,12);card.setBackground(shape(panel(),16));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=8;historyList.addView(card,lp);LinearLayout details=col();details.addView(text(subject,14,true,fg()));double pace=(duration>0)?marks/(duration/60000.0):0;details.addView(text(new SimpleDateFormat("dd MMM yyyy, hh:mm a",Locale.getDefault()).format(new Date(date))+"  •  "+fmt(duration)+String.format(Locale.getDefault(),"  •  %.2f marks/min",pace),10,false,muted()));card.addView(details,new LinearLayout.LayoutParams(0,-2,1));LinearLayout score=col();score.setGravity(Gravity.RIGHT);score.addView(text(String.format(Locale.getDefault(),"%.1f / %d",marks,max),15,true,accent()));score.addView(text(String.format(Locale.getDefault(),"%.1f%%",marks*100.0/max),11,false,muted()));card.addView(score); }c.close();}}
    @Override public void onBackPressed(){if(running){new AlertDialog.Builder(this).setMessage("Your exam timer is running. Leave the screen? The timer will continue.").setPositiveButton("LEAVE",(d,w)->super.onBackPressed()).setNegativeButton("STAY",null).show();}else super.onBackPressed();}
    @Override protected void onDestroy(){super.onDestroy();handler.removeCallbacksAndMessages(null);if(tone!=null)tone.release();}

    private static class DB extends SQLiteOpenHelper{
        DB(Context c){super(c,"exampulse.db",null,1);}public void onCreate(SQLiteDatabase d){d.execSQL("CREATE TABLE exams(id INTEGER PRIMARY KEY AUTOINCREMENT, subject TEXT, marks REAL, max_marks INTEGER, duration_ms INTEGER, completed_at INTEGER)");}public void onUpgrade(SQLiteDatabase d,int o,int n){}
        void insert(String s,double m,int max,long dur,long date){ContentValues v=new ContentValues();v.put("subject",s);v.put("marks",m);v.put("max_marks",max);v.put("duration_ms",dur);v.put("completed_at",date);getWritableDatabase().insert("exams",null,v);}
        int total(){Cursor c=getReadableDatabase().rawQuery("SELECT COUNT(*) FROM exams",null);int n=0;if(c.moveToFirst())n=c.getInt(0);c.close();return n;}
        String averagePercent(){Cursor c=getReadableDatabase().rawQuery("SELECT AVG(marks*100.0/max_marks) FROM exams",null);double n=0;if(c.moveToFirst()&&!c.isNull(0))n=c.getDouble(0);c.close();return String.format(Locale.getDefault(),"%.1f",n);}
        int count(String s){Cursor c=getReadableDatabase().rawQuery("SELECT COUNT(*) FROM exams WHERE subject=?",new String[]{s});int n=0;if(c.moveToFirst())n=c.getInt(0);c.close();return n;}
        Cursor recent(){return getReadableDatabase().rawQuery("SELECT * FROM exams ORDER BY completed_at DESC LIMIT 12",null);}
    }
}
