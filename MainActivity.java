package com.reivax.player;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.io.*;
import org.json.*;

public class MainActivity extends Activity {
 final int gold=0xffffc94d, black=0xff101010, white=0xfff5f5f5;
 final ArrayList<Uri> songs=new ArrayList<>(); final ArrayList<String> names=new ArrayList<>();
 MediaPlayer player; int index=-1; boolean shuffle,repeat,ready; SharedPreferences prefs;
 FrameLayout backdrop; LinearLayout root,library; TextView current,artist,lyrics; ImageView art; Button play; VideoView video; Visual visual;
 final android.os.Handler handler=new android.os.Handler(); String lyricText=""; final Random random=new Random();
 public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("library",0);load();getWindow().setStatusBarColor(black);getWindow().setNavigationBarColor(black);render();handler.post(tick);}
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER);t.setShadowLayer(3,1,1,0xff000000);return t;}
 Button button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setTextColor(gold);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff292929));b.setOnClickListener(v->r.run());return b;}
 void render(){root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(12),dp(8),dp(12),dp(6));root.setBackgroundColor(0x55000000);
 FrameLayout screen=new FrameLayout(this);setContentView(screen);backdrop=new FrameLayout(this);screen.addView(backdrop,new FrameLayout.LayoutParams(-1,-1));screen.addView(root,new FrameLayout.LayoutParams(-1,-1));applyBackground();
 root.addView(label("REIVAX",32,gold));root.addView(label("OFFLINE MUSIC PLAYER",12,white));
 LinearLayout actions=new LinearLayout(this);root.addView(actions);actions.addView(button("Appearance",()->appearance()),new LinearLayout.LayoutParams(0,-2,1));actions.addView(button("Lyrics / video",()->extras()),new LinearLayout.LayoutParams(0,-2,1));
 art=new ImageView(this);art.setScaleType(ImageView.ScaleType.FIT_CENTER);root.addView(art,new LinearLayout.LayoutParams(-1,dp(100)));showArt();
 current=label(index<0?"Select a song":names.get(index),18,white);root.addView(current);artist=label("",14,gold);root.addView(artist);
 visual=new Visual();root.addView(visual,new LinearLayout.LayoutParams(-1,dp(30)));
 lyrics=label("",14,white);lyrics.setMaxLines(3);root.addView(lyrics);showLyrics();
 LinearLayout controls=new LinearLayout(this);root.addView(controls);controls.addView(button("Previous",()->step(-1)),new LinearLayout.LayoutParams(0,-2,1));play=button(ready&&player!=null&&player.isPlaying()?"Pause":"Play",()->toggle());controls.addView(play,new LinearLayout.LayoutParams(0,-2,1));controls.addView(button("Next",()->step(1)),new LinearLayout.LayoutParams(0,-2,1));
 LinearLayout modes=new LinearLayout(this);root.addView(modes);Button sh=button("Shuffle: "+(shuffle?"On":"Off"),()->{});sh.setOnClickListener(v->{shuffle=!shuffle;sh.setText("Shuffle: "+(shuffle?"On":"Off"));});Button rep=button("Repeat: "+(repeat?"On":"Off"),()->{});rep.setOnClickListener(v->{repeat=!repeat;rep.setText("Repeat: "+(repeat?"On":"Off"));if(ready&&player!=null)player.setLooping(repeat);});modes.addView(sh,new LinearLayout.LayoutParams(0,-2,1));modes.addView(rep,new LinearLayout.LayoutParams(0,-2,1));
 root.addView(button("+ Add music",()->pick(1,"audio/*",true)));root.addView(label("Music library",17,gold));ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));library=new LinearLayout(this);library.setOrientation(1);scroll.addView(library);refresh();}
 void appearance(){new AlertDialog.Builder(this).setTitle("Background").setItems(new String[]{"Black & gold","Midnight blue","Deep purple","Gallery photo","Album artwork"},(d,n)->{if(n==3)pick(2,"image/*",false);else{prefs.edit().putInt("theme",n).apply();applyBackground();}}).show();}
 void applyBackground(){backdrop.removeAllViews();int theme=prefs.getInt("theme",0);int[] colors={0xff101010,0xff06182f,0xff261037};backdrop.setBackgroundColor(colors[theme<3?theme:0]);
 if(theme==3){try{ImageView img=new ImageView(this);img.setScaleType(ImageView.ScaleType.CENTER_CROP);img.setImageURI(Uri.parse(prefs.getString("photo","")));backdrop.addView(img,new FrameLayout.LayoutParams(-1,-1));}catch(Exception ignored){}}
 if(theme==4){byte[] a=artBytes();if(a!=null){ImageView img=new ImageView(this);img.setScaleType(ImageView.ScaleType.CENTER_CROP);img.setImageBitmap(BitmapFactory.decodeByteArray(a,0,a.length));backdrop.addView(img,new FrameLayout.LayoutParams(-1,-1));}}
 String v=videoUri();if(!v.isEmpty()){video=new VideoView(this);backdrop.addView(video,new FrameLayout.LayoutParams(-1,-1));video.setOnPreparedListener(p->{p.setVolume(0,0);p.setLooping(true);video.start();});video.setVideoURI(Uri.parse(v));}else video=null;}
 void extras(){new AlertDialog.Builder(this).setTitle("Now playing display").setItems(new String[]{"Attach lyrics (.txt or .lrc)","Attach silent looping video","Remove lyrics","Remove video"},(d,n)->{if(index<0){toast("Select a song first");return;}if(n==0)pick(3,"*/*",false);else if(n==1)pick(4,"video/*",false);else if(n==2){prefs.edit().remove(key("lyrics")).apply();lyricText="";showLyrics();}else{prefs.edit().remove(key("video")).apply();applyBackground();}}).show();}
 String key(String s){return s+":"+(index>=0?songs.get(index).toString():"");}
 String videoUri(){return index<0?"":prefs.getString(key("video"),"");}
 void pick(int req,String type,boolean multi){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(type);i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,multi);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,req);}
 protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(result!=RESULT_OK||data==null)return;
 if(req==1){if(data.getClipData()!=null){for(int i=0;i<data.getClipData().getItemCount();i++)add(data.getClipData().getItemAt(i).getUri());}else add(data.getData());save();refresh();return;}
 Uri u=data.getData();if(u==null)return;try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception e){toast("Cannot retain file access");return;}
 if(req==2){prefs.edit().putString("photo",u.toString()).putInt("theme",3).apply();applyBackground();}else if(req==3&&index>=0){prefs.edit().putString(key("lyrics"),u.toString()).apply();loadLyrics();showLyrics();}else if(req==4&&index>=0){prefs.edit().putString(key("video"),u.toString()).apply();applyBackground();}}
 void load(){try{JSONArray a=new JSONArray(prefs.getString("songs","[]"));for(int i=0;i<a.length();i++){Uri u=Uri.parse(a.getString(i));songs.add(u);names.add(name(u));}}catch(Exception ignored){}}
 String name(Uri u){try(Cursor c=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())return c.getString(0);}catch(Exception ignored){}return "Audio file";}
 void save(){JSONArray a=new JSONArray();for(Uri u:songs)a.put(u.toString());prefs.edit().putString("songs",a.toString()).apply();}
 void add(Uri u){if(u==null||songs.contains(u))return;try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception e){return;}songs.add(u);names.add(name(u));}
 void refresh(){library.removeAllViews();if(songs.isEmpty()){library.addView(label("Add audio files from your phone.",15,white));return;}for(int i=0;i<songs.size();i++){final int n=i;Button b=button(names.get(i),()->start(n));b.setAllCaps(false);b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);library.addView(b);}}
 MediaMetadataRetriever metadata(){MediaMetadataRetriever m=new MediaMetadataRetriever();try{m.setDataSource(this,songs.get(index));return m;}catch(Exception e){try{m.release();}catch(Exception ignored){}return null;}}
 byte[] artBytes(){if(index<0)return null;MediaMetadataRetriever m=metadata();if(m==null)return null;try{return m.getEmbeddedPicture();}catch(Exception e){return null;}finally{try{m.release();}catch(Exception ignored){}}}
 void showArt(){byte[] a=artBytes();art.setImageBitmap(a==null?null:BitmapFactory.decodeByteArray(a,0,a.length));if(a==null)art.setImageDrawable(new android.graphics.drawable.ColorDrawable(0x55222222));}
 void showTrack(){current.setText(names.get(index));String a="";MediaMetadataRetriever m=metadata();if(m!=null){try{String s=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);if(s!=null)a=s;}finally{try{m.release();}catch(Exception ignored){}}}artist.setText(a);showArt();loadLyrics();showLyrics();applyBackground();}
 void loadLyrics(){lyricText="";String s=prefs.getString(key("lyrics"),"");if(s.isEmpty())return;try(BufferedReader r=new BufferedReader(new InputStreamReader(getContentResolver().openInputStream(Uri.parse(s)),"UTF-8"))){String line;StringBuilder b=new StringBuilder();while((line=r.readLine())!=null&&b.length()<200000)b.append(line).append('\n');lyricText=b.toString();}catch(Exception ignored){toast("Lyrics unavailable");}}
 void showLyrics(){lyrics.setText(lyricText.isEmpty()?"":lyricText.trim());}
 void start(int n){if(n<0||n>=songs.size())return;release();index=n;showTrack();try{player=new MediaPlayer();player.setDataSource(this,songs.get(n));player.setOnPreparedListener(p->{if(p!=player)return;ready=true;p.setLooping(repeat);p.start();play.setText("Pause");});player.setOnCompletionListener(p->{if(p==player)step(1);});player.setOnErrorListener((p,w,e)->{if(p==player){release();play.setText("Play");toast("Cannot play this file");}return true;});play.setText("Loading");player.prepareAsync();}catch(Exception e){release();play.setText("Play");toast("File unavailable");}}
 void toggle(){if(player==null){if(!songs.isEmpty())start(index<0?0:index);return;}if(!ready)return;try{if(player.isPlaying()){player.pause();play.setText("Play");}else{player.start();play.setText("Pause");}}catch(Exception ignored){}}
 void step(int d){if(songs.isEmpty())return;int n=index<0?0:(index+d+songs.size())%songs.size();if(shuffle&&songs.size()>1){do{n=random.nextInt(songs.size());}while(n==index);}start(n);}
 void release(){ready=false;if(player!=null){player.release();player=null;}}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 final Runnable tick=new Runnable(){public void run(){if(visual!=null)visual.invalidate();handler.postDelayed(this,100);}};
 class Visual extends View {Paint p=new Paint(1);Visual(){super(MainActivity.this);}protected void onDraw(Canvas c){super.onDraw(c);p.setColor(gold);boolean active=ready&&player!=null&&player.isPlaying();float w=getWidth()/32f,h=getHeight();long t=android.os.SystemClock.uptimeMillis()/100;for(int i=0;i<32;i++){float v=active?(float)(.25+.65*Math.abs(Math.sin(i*1.7+t*.32))):.12f;c.drawRoundRect(i*w+1,h*(1-v),(i+1)*w-1,h,2,2,p);}}}
 protected void onDestroy(){handler.removeCallbacks(tick);release();if(video!=null)video.stopPlayback();super.onDestroy();}
}
