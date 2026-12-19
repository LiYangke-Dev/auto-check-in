package com.autocheck.app;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

public final class UpdateProvider extends ContentProvider {
 static final String MIME="application/vnd.android.package-archive";
 static Uri uri(Context c,String hash){
  return Uri.parse("content://"+c.getPackageName()+".updates/"+hash+".apk");
 }
 @Override public boolean onCreate(){return true;}
 private File apk(Uri uri){
  String name=uri.getLastPathSegment();
  if(name==null||!name.matches("[0-9a-f]{64}\\.apk")||uri.getPathSegments().size()!=1)
   throw new IllegalArgumentException("Invalid update URI");
  return new File(getContext().getCacheDir(),name);
 }
 @Override public String getType(Uri uri){return MIME;}
 @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
  if(!"r".equals(mode))throw new FileNotFoundException();
  return ParcelFileDescriptor.open(apk(uri),ParcelFileDescriptor.MODE_READ_ONLY);
 }
 @Override public Cursor query(Uri uri,String[] columns,String selection,String[] args,String sort){
  File file=apk(uri);
  if(columns==null)columns=new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
  MatrixCursor cursor=new MatrixCursor(columns);
  MatrixCursor.RowBuilder row=cursor.newRow();
  for(String key:columns){
   if(OpenableColumns.DISPLAY_NAME.equals(key))row.add("AutoCheckIn.apk");
   else if(OpenableColumns.SIZE.equals(key))row.add(file.length());
   else row.add(null);
  }
  return cursor;
 }
 @Override public Uri insert(Uri uri,ContentValues values){throw new UnsupportedOperationException();}
 @Override public int delete(Uri uri,String where,String[] args){throw new UnsupportedOperationException();}
 @Override public int update(Uri uri,ContentValues v,String where,String[] args){throw new UnsupportedOperationException();}
}
