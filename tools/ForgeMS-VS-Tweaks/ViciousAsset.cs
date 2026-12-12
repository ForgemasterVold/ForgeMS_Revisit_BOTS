using MapleLib.WzLib;using MapleLib.WzLib.Util;using MapleLib.WzLib.WzProperties;
string input=@"C:\ForgeMS_current\ForgeMS_clean\new client Dec push\Client\Npc.wz";
var enc=WzTool.DetectMapleVersion(input,out short version);using var wz=new WzFile(input,version,enc);
if(wz.ParseWzFile()!=WzFileParseStatus.Success)throw new Exception("Npc parse");
var image=wz.WzDirectory.GetImageByName("1012002.img");if(!image.ParseImage())throw new Exception("Vicious parse");
var info=image["info"]??throw new Exception("Vicious info");
// Remove only the client's embedded dialogue so FM clicks reach the server.
// The server XML retains refine_henesys for Vicious outside the FM.
var script=info["script"];if(script!=null)((IPropertyContainer)info).RemoveProperty(script);image.Changed=true;
wz.SaveToDisk(".ioc-pass/Release/Npc.wz",false,enc);Console.WriteLine("Vicious client dialogue delegates to the server; Henesys server routing preserved.");
