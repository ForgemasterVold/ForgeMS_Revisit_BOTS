using MapleLib.WzLib;using MapleLib.WzLib.Util;using System.Text.Json;
string path=".ioc-pass/Release/Item.wz";var enc=WzTool.DetectMapleVersion(path,out short version);using var wz=new WzFile(path,version,enc);if(wz.ParseWzFile()!=WzFileParseStatus.Success)throw new Exception("Item parse");
var pets=wz.WzDirectory.GetDirectoryByName("Pet");int count=0;
foreach(var entry in JsonDocument.Parse(File.ReadAllText(".ioc-pass/excluded-pets.json")).RootElement.EnumerateArray()){string name=entry.GetProperty("id").GetInt32().ToString("D7")+".img";var img=pets.GetImageByName(name);if(img!=null){pets.RemoveImage(img);count++;}}
if(count!=18)throw new Exception("Expected exactly 18 excluded pet images");wz.SaveToDisk(path+".next",false,enc);wz.Dispose();File.Move(path+".next",path,true);Console.WriteLine("Removed 18 non-v83 pet images from release Item.wz.");
