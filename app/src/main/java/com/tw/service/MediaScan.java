package com.tw.service;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Locale;

import android.os.FileUtils;
import android.util.Log;

public class MediaScan {
	private final ArrayList<String> video = new ArrayList<String>();
	private final ArrayList<String> music = new ArrayList<String>();

	private void scanPath(String volume, String path) {
		File file = new File(volume + "/" + path);
		if (file.isDirectory()) {
			if (!new File(file, ".nomedia").exists()) {
				File[] files = file.listFiles();
				if(files != null) {
					boolean isVideo = false;
					boolean isMusic = false;
					for (File f : files) {
						if (f.canRead()) {
							String n = f.getName().toUpperCase(Locale.ENGLISH);
							if (!n.startsWith(".")) {
								if (f.isDirectory()) {
									if(!(n.startsWith("PROGRAM") ||
											n.startsWith("SYSTEM") ||
											n.startsWith("IGO") ||
											n.equals("SYGIC") ||
											n.equals("AURA") ||
											n.equals("PAPAGO") ||
											n.equals("TOMTOM") ||
											n.equals("$RECYCLE.BIN") ||
											n.equals("WINDOWS") ||
											n.equals("BOOT") ||
											n.equals("LOST.DIR") ||
											n.equals("DCIM") ||
											n.contains("NAVI"))) {
										scanPath(volume, path + "/" + f.getName());
									}
								} else {
									if (!isVideo) {
										if (n.endsWith(".AVI") ||
												n.endsWith(".ASF") ||
												n.endsWith(".WMV") ||
												n.endsWith(".M2T") ||
												n.endsWith(".MTS") ||
												n.endsWith(".TS") ||
												n.endsWith(".MPG") ||
												n.endsWith(".M2P") ||
												n.endsWith(".MP4") ||
												n.endsWith(".FLV") ||
												n.endsWith(".SWF") ||
												n.endsWith(".VOB") ||
												n.endsWith(".MKV") ||
												n.endsWith(".DIVX") ||
												n.endsWith(".XVID") ||
												n.endsWith(".MOV") ||
												n.endsWith(".RMVB") ||
												n.endsWith(".RV") ||
												n.endsWith(".3GP") ||
												n.endsWith(".PMP") ||
												n.endsWith(".TP") ||
												n.endsWith(".TRP") ||
												n.endsWith(".RM") ||
												n.endsWith(".WEBM") ||
												n.endsWith(".M2TS") ||
												n.endsWith(".SSIF") ||
												n.endsWith(".MPEG") ||
												n.endsWith(".MPE") ||
												n.endsWith(".M3U8") ||
												n.endsWith(".M4V") ||
												n.endsWith(".3G2") ||
												n.endsWith(".F4V") ||
												n.endsWith(".3GPP")) {
											isVideo = true;
										}
									}
									if(!isMusic) {
										if (n.endsWith(".MP3") ||
												n.endsWith(".WMA") ||
												n.endsWith(".AAC") ||
												n.endsWith(".OGG") ||
												n.endsWith(".PCM") ||
												n.endsWith(".M4A") ||
												n.endsWith(".AC3") ||
												n.endsWith(".EC3") ||
												n.endsWith(".DTSHD") ||
												n.endsWith(".MKA") ||
												n.endsWith(".RA") ||
												n.endsWith(".WAV") ||
												n.endsWith(".CD") ||
												n.endsWith(".AMR") ||
												n.endsWith(".MP2") ||
												n.endsWith(".APE") ||
												n.endsWith(".DTS") ||
												n.endsWith(".DSF") ||
												n.endsWith(".DFF") ||
												n.endsWith(".FLAC") ||
												n.endsWith(".MIDI") ||
												n.endsWith(".MID") ||
												n.endsWith(".MPC") ||
												n.endsWith(".TTA") ||
												n.endsWith(".ASX") ||
												n.endsWith(".AIFF") ||
												n.endsWith(".AU")) {
											isMusic = true;
										}
									}
								}
							}
						}
					}
					if (isVideo) {
						video.add(path);
					}
					if (isMusic) {
						music.add(path);
					}
				}
			}
		}
	}
	
	public void scanMedia(String volume) {
		String path = null;
		video.clear();
		music.clear();
		try {
			scanPath(volume, ".");
			if(volume.startsWith("/storage/usb") || volume.startsWith("/storage/extsd")) {
				path = "/data/tw/" + volume.substring(9);
			} else {
				path = volume + "/DCIM";
			}
			new File(path).mkdir();
			FileUtils.setPermissions(path, 0755, -1, -1);
		} catch (Exception e) {
		}
		try {
			BufferedWriter bw = null;
			try {
				bw = new BufferedWriter(new FileWriter(path + "/.video"));
				for (String v : video) {
					bw.write(v);
					bw.write('\n');
				}
				bw.flush();
			} catch (Exception e) {
				new File(path + "/.video").delete();
			} finally {
				if(bw != null) {
					bw.close();
					bw = null;
				}
			}
			FileUtils.setPermissions(path + "/.video", 0666, -1, -1);
		} catch (Exception e) {
		}
		video.clear();
		try {
			BufferedWriter bw = null;
			try {
				bw = new BufferedWriter(new FileWriter(path + "/.music"));
				for (String v : music) {
					bw.write(v);
					bw.write('\n');
				}
				bw.flush();
			} catch (Exception e) {
				new File(path + "/.music").delete();
			} finally {
				if(bw != null) {
					bw.close();
					bw = null;
				}
			}
			FileUtils.setPermissions(path + "/.music", 0666, -1, -1);
		} catch (Exception e) {
		}
		music.clear();
	}
}
