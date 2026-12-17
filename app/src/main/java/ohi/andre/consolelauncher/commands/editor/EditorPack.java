package ohi.andre.consolelauncher.commands.editor;

import android.content.Context;
import android.content.res.Resources;
import android.widget.EditText;

import java.io.File;

import ohi.andre.consolelauncher.commands.CommandGroup;
import ohi.andre.consolelauncher.commands.ExecutePack;

/**
 * Created by francescoandreuzzi on 25/01/2017.
 */

public class EditorPack extends ExecutePack {

    public File editFile;
    public EditText editText;

    public Resources resources;

    public EditorPack(CommandGroup group, File file, Context context, EditText editText) {
        super(group);

        this.editText = editText;
        editFile = file;
        this.context = context;
        this.resources = context.getResources();
    }
}
