package ohi.andre.consolelauncher.managers.music;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Binder;
import android.os.IBinder;
import android.os.PowerManager;
import androidx.core.app.NotificationCompat;
import androidx.core.app.RemoteInput;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

import ohi.andre.consolelauncher.LauncherActivity;
import ohi.andre.consolelauncher.MainManager;
import ohi.andre.consolelauncher.R;
import ohi.andre.consolelauncher.utils.PrivateIOReceiver;
import ohi.andre.consolelauncher.utils.PublicIOReceiver;
import ohi.andre.consolelauncher.utils.Utils;

public class MusicService extends Service implements
        MediaPlayer.OnPreparedListener, MediaPlayer.OnErrorListener,
        MediaPlayer.OnCompletionListener {

    public static final int NOTIFY_ID=100001;
    private static final String CHANNEL_ID = "music";

    private MediaPlayer player;
    private List<Song> songs;
    private int songPosn;
    private final IBinder musicBind = new MusicBinder();
    private String songTitle = Utils.EMPTYSTRING;
    private boolean shuffle=false;

    private long lastNotificationChange;

//    do not touch the song playback from here

    public void onCreate(){
        super.onCreate();
        songPosn=0;
        player = new MediaPlayer();
        initMusicPlayer();

        lastNotificationChange = System.currentTimeMillis();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if(System.currentTimeMillis() - lastNotificationChange >= 500) showNotification();

//        the launcher starts it again; alone it has no songs
        return START_NOT_STICKY;
    }

    @Override
    public void onPrepared(MediaPlayer mp) {
        mp.start();
        showNotification();
    }

    public void initMusicPlayer(){
        player.setWakeMode(getApplicationContext(), PowerManager.PARTIAL_WAKE_LOCK);
        player.setAudioStreamType(AudioManager.STREAM_MUSIC);
        player.setOnPreparedListener(this);
        player.setOnCompletionListener(this);
        player.setOnErrorListener(this);
    }

    public void setList(List<Song> theSongs) {
        songs = theSongs;
        if(shuffle) Collections.shuffle(songs);
    }

    public class MusicBinder extends Binder {
        MusicService getService() {
            return MusicService.this;
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return musicBind;
    }

    @Override
    public boolean onUnbind(Intent intent){
        return super.onUnbind(intent);
    }

    public String playSong(){
        if(songs.size() == 0) return getString(R.string.no_songs);

        try {
            player.reset();
        } catch (Exception e) {
//            no need to log this error, as this will occur everytime
            Utils.log(e);
        }

        Song playSong = songs.get(songPosn);

        songTitle = playSong.getTitle();
        long id = playSong.getID();
        if(id == -1) {
            String path = playSong.getPath();
            try {
                player.setDataSource(path);
            } catch (IOException e) {
                Utils.log(e);
                Utils.toFile(e);
                return null;
            }
        } else {
            long currSong = playSong.getID();
            Uri trackUri = ContentUris.withAppendedId(android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, currSong);
            try {
                player.setDataSource(getApplicationContext(), trackUri);
            }
            catch(Exception e) {
                Utils.log(e);
                Utils.toFile(e);
                return null;
            }
        }
        player.prepareAsync();

        return playSong.getTitle();
    }

    public void setSong(int songIndex){
        songPosn = songIndex;
    }

    @Override
    public void onCompletion(MediaPlayer mp) {
        if(player.getCurrentPosition()>0){
            mp.reset();
            playNext();
        }
    }

    @Override
    public boolean onError(MediaPlayer mp, int what, int extra) {
        mp.reset();
        return false;
    }

    private void showNotification() {
        if(songTitle == null || songTitle.length() == 0) return;

        lastNotificationChange = System.currentTimeMillis();
        try {
            startForeground(NOTIFY_ID, buildNotification(getApplicationContext(), songTitle, player.isPlaying()));
        } catch (RuntimeException e) {
//            Android can refuse, or the player is gone
            Utils.log(e);
        }
    }

    public static Notification buildNotification(Context context, String songTitle, boolean playing) {
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID, context.getString(R.string.music_channel), NotificationManager.IMPORTANCE_LOW);
        context.getSystemService(NotificationManager.class).createNotificationChannel(channel);

        Intent notIntent = new Intent(context, LauncherActivity.class);
        PendingIntent pendInt = PendingIntent.getActivity(context, 0, notIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String label = "cmd";
        RemoteInput remoteInput = new RemoteInput.Builder(PrivateIOReceiver.TEXT)
                .setLabel(label)
                .build();

//        Mutable, because Android puts what's typed in it. That needs a receiver that can't be someone else's.
        Intent i = new Intent(PublicIOReceiver.ACTION_CMD).setPackage(context.getPackageName());
        i.putExtra(MainManager.MUSIC_SERVICE, true);
        PendingIntent typed = PendingIntent.getBroadcast(context.getApplicationContext(), 10, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);

        return new NotificationCompat.Builder(context, CHANNEL_ID)
                .setContentIntent(pendInt)
                .setSmallIcon(R.drawable.ic_notification)
                .setTicker(songTitle)
                .setOngoing(true)
                .setContentTitle(context.getString(playing ? R.string.music_playing : R.string.music_paused))
                .setContentText(songTitle)
                .addAction(new NotificationCompat.Action.Builder(R.drawable.ic_notification, label, typed).addRemoteInput(remoteInput).build())
                .build();
    }

    public int getPosn(){
        return player.getCurrentPosition();
    }

    public int getDur(){
        return player.getDuration();
    }

    public boolean isPng(){
        return player.isPlaying();
    }

    public void pausePlayer(){
        player.pause();
        showNotification();
    }

    public void stop() {
        try {
            player.stop();
        } catch (Exception e) {}

        try {
            player.release();
        } catch (Exception e) {}

        setSong(0);
    }

    public void playPlayer() {
        player.start();
        showNotification();
    }

    public void seek(int posn){
        player.seekTo(posn);
    }

    public void go(){
        player.start();
    }

    public String playPrev(){
        if(songs.size() == 0) return getString(R.string.no_songs);
        songPosn = previous();
        return playSong();
    }

    public String playNext() {
        if(songs.size() == 0) return getString(R.string.no_songs);
        songPosn = next();
        return playSong();
    }

    private int next() {
        int pos = songPosn + 1;
        if(pos == songs.size()) pos = 0;
        return pos;
    }

    private int previous() {
        int pos = songPosn - 1;
        if(pos < 0) pos = songs.size() - 1;
        return pos;
    }

    public int getSongIndex() {
        return songPosn;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        player.release();

        stopForeground(true);
    }

    public void setShuffle(boolean shuffle){
        this.shuffle = shuffle;
    }

}