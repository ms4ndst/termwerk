package ohi.andre.consolelauncher.commands.main.raw;

import android.view.KeyEvent;
import android.media.AudioManager;
import android.content.Context;
import ohi.andre.consolelauncher.R;
import ohi.andre.consolelauncher.commands.CommandAbstraction;
import ohi.andre.consolelauncher.commands.ExecutePack;
import ohi.andre.consolelauncher.commands.main.MainPack;
import ohi.andre.consolelauncher.commands.main.specific.ParamCommand;
import ohi.andre.consolelauncher.managers.music.MusicManager2;
import ohi.andre.consolelauncher.managers.music.Song;
import ohi.andre.consolelauncher.utils.Utils;

public class music extends ParamCommand {

    private enum Param implements ohi.andre.consolelauncher.commands.main.Param {
        next {

            @Override
            public String exec(ExecutePack pack) {
                if(((MainPack) pack).player == null) {
                    press(pack.context, KeyEvent.KEYCODE_MEDIA_NEXT);
                    return null;
                }

                String title = ((MainPack) pack).player.playNext();
                if(title != null) return pack.context.getString(R.string.output_playing) + Utils.SPACE + title;
                return null;
            }
        },
        previous {

            @Override
            public String exec(ExecutePack pack) {
                if(((MainPack) pack).player == null) {
                    press(pack.context, KeyEvent.KEYCODE_MEDIA_PREVIOUS);
                    return null;
                }

                String title = ((MainPack) pack).player.playPrev();
                if(title != null) return pack.context.getString(R.string.output_playing) + Utils.SPACE + title;
                return null;
            }
        },
        ls {

            @Override
            public String exec(ExecutePack pack) {
                if(((MainPack) pack).player == null) return pack.context.getString(R.string.output_musicdisabled);

                return ((MainPack) pack).player.lsSongs();
            }
        },
        play {

            @Override
            public String exec(ExecutePack pack) {
                if(((MainPack) pack).player == null) {
                    press(pack.context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
                    return null;
                }

                String title = ((MainPack) pack).player.play();
                if(title == null) return null;
                return pack.context.getString(R.string.output_playing) + Utils.SPACE + title;
            }
        },
        stop {

            @Override
            public String exec(ExecutePack pack) {
                if(((MainPack) pack).player == null) {
                    press(pack.context, KeyEvent.KEYCODE_MEDIA_PAUSE);
                    return null;
                }

                ((MainPack) pack).player.stop();
                return null;
            }
        },
        select {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.SONG};
            }

            @Override
            public String exec(ExecutePack pack) {
                if(((MainPack) pack).player == null) return pack.context.getString(R.string.output_musicdisabled);

                String s = pack.getString();
                return ((MainPack) pack).player.select(s) ? null : pack.context.getString(R.string.output_songnotfound);
            }

            @Override
            public String onArgNotFound(ExecutePack pack, int indexNotFound) {
                return pack.context.getString(R.string.output_songnotfound);
            }
        },
        info {

            @Override
            public String exec(ExecutePack pack) {
                if(((MainPack) pack).player == null) return pack.context.getString(R.string.output_musicdisabled);

                StringBuilder builder = new StringBuilder();

                MusicManager2 m = ((MainPack) pack).player;
                Song song = m.get(m.getSongIndex());
                if(song == null) return pack.context.getString(R.string.output_songnotfound);

                builder.append("Name: ").append(song.getTitle()).append(Utils.NEWLINE);
                if(song.getID() == -1) builder.append("Path: ").append(song.getPath()).append(Utils.NEWLINE);
                builder.append(Utils.NEWLINE);

                int curS = m.getCurrentPosition() / 1000;
                int curMin = 0;
                if(curS >= 60) {
                    curMin = curS / 60;
                    curS = curS % 60;
                }

                int s = m.getDuration() / 1000;
                int min = 0;
                if(s >= 60) {
                    min = s / 60;
                    s = s % 60;
                }

                builder.append(curMin > 0 ? curMin + "." + curS : curS + "s").append(" of ").append(min > 0 ? min + "." + s : s + "s").append(" (").append(Utils.percentage(m.getCurrentPosition(), m.getDuration())).append("%)");
                return builder.toString();
            }
        },
        seekto {
            @Override
            public int[] args() {
                return new int[] {CommandAbstraction.INT};
            }

            @Override
            public String exec(ExecutePack pack) {
                if(((MainPack) pack).player == null) return pack.context.getString(R.string.output_musicdisabled);

                ((MainPack) pack).player.seekTo(pack.getInt() * 1000);
                return null;
            }

            @Override
            public String onArgNotFound(ExecutePack pack, int indexNotFound) {
                return pack.context.getString(R.string.invalid_integer);
            }
        };

        static Param get(String p) {
            p = p.toLowerCase();
            Param[] ps = values();
            for (Param p1 : ps)
                if (p.endsWith(p1.label()))
                    return p1;
            return null;
        }

        static String[] labels() {
            Param[] ps = values();
            String[] ss = new String[ps.length];

            for (int count = 0; count < ps.length; count++) {
                ss[count] = ps[count].label();
            }

            return ss;
        }

        @Override
        public String label() {
            return Utils.MINUS + name();
        }

        @Override
        public String onArgNotFound(ExecutePack pack, int indexNotFound) {
            return null;
        }

        @Override
        public String onNotArgEnough(ExecutePack pack, int n) {
            return pack.context.getString(R.string.help_music);
        }

        @Override
        public int[] args() {
            return new int[0];
        }
    }

//    for whichever app is playing
    private static void press(Context context, int key) {
        AudioManager audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
    }

    @Override
    protected ohi.andre.consolelauncher.commands.main.Param paramForString(MainPack pack, String param) {
        return Param.get(param);
    }

    @Override
    public int priority() {
        return 4;
    }

    @Override
    public int helpRes() {
        return R.string.help_music;
    }

    @Override
    public String[] params() {
        return Param.labels();
    }

    @Override
    protected String doThings(ExecutePack pack) {
        return null;
    }
}
