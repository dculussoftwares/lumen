package com.softwares.bannari.whatstouch.Utils;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.content.PermissionChecker;

public class PermissionUtil {
	@SuppressLint("NewApi")
	public static boolean isGranted(Context context, String permission) {

		boolean result = true;

		int targetSdkVersion = 23;

		try {
			final PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
			targetSdkVersion = info.applicationInfo.targetSdkVersion;
		} catch (PackageManager.NameNotFoundException e) {
			e.printStackTrace();
		}

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
			if (targetSdkVersion >= Build.VERSION_CODES.M) {

				result = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
			} else {

				result = PermissionChecker.checkSelfPermission(context,
						permission) == PermissionChecker.PERMISSION_GRANTED;
			}
		}

		return result;
	}
}
