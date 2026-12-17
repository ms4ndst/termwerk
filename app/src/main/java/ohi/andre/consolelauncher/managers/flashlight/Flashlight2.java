/*
 *     Copyright (C) 2016  Merbin J Anselm <merbinjanselm@gmail.com>
 *
 *     This program is free software; you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation; either version 2 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License along
 *     with this program; if not, write to the Free Software Foundation, Inc.,
 *     51 Franklin Street, Fifth Floor, Boston, MA 02110-1301 USA.
 */

package ohi.andre.consolelauncher.managers.flashlight;

import ohi.andre.consolelauncher.utils.Utils;
import ohi.andre.consolelauncher.R;
import android.annotation.TargetApi;
import android.content.Context;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;


/**
 * Created by I327891 on 04-Feb-17.
 */

@TargetApi(23)
public class Flashlight2 extends Flashlight {

    public static final String TYPE = Constants.ID_DEVICE_OUTPUT_TORCH_FLASH_NEW;

    private String camera;

    public Flashlight2(Context context) {
        super(context);
    }

    @Override
    protected void turnOn() {
        if (!this.getStatus()) {
            CameraManager mCameraManager = (CameraManager) this.mContext.getSystemService(Context.CAMERA_SERVICE);
            try {
                for (String id : mCameraManager.getCameraIdList()) {
                    if (Boolean.TRUE.equals(mCameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                        this.camera = id;
                        break;
                    }
                }
            } catch (CameraAccessException e) {
                Utils.sendOutput(mContext, Utils.describe(mContext, e));
                return;
            }
            if (this.camera == null) {
                Utils.sendOutput(mContext, R.string.flash_none);
                return;
            }
            try {
                mCameraManager.setTorchMode(this.camera, true);
                this.updateStatus(true);
            } catch (CameraAccessException e) {
                Utils.sendOutput(mContext, Utils.describe(mContext, e));
            }
        }
    }

    @Override
    protected void turnOff() {
        if (this.getStatus()) {
            if (this.camera != null) {
                CameraManager mCameraManager = (CameraManager) this.mContext.getSystemService(Context.CAMERA_SERVICE);
                try {
                    mCameraManager.setTorchMode(this.camera, false);
                } catch (CameraAccessException e) {
                    Utils.sendOutput(mContext, Utils.describe(mContext, e));
                    return;
                }
                this.updateStatus(false);
            }
        }
    }
}
