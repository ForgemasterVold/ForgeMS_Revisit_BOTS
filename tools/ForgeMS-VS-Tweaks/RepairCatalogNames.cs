using MapleLib.WzLib;using MapleLib.WzLib.Util;using MapleLib.WzLib.WzProperties;using MapleLib.WzLib.Serializer;using System.Text.Json;
string path=".ioc-pass/Release/String.wz";var enc=WzTool.DetectMapleVersion(path,out short version);using var wz=new WzFile(path,version,enc);if(wz.ParseWzFile()!=WzFileParseStatus.Success)throw new Exception("String parse");
var eqp=wz.WzDirectory.GetImageByName("Eqp.img");eqp.ParseImage();var pets=wz.WzDirectory.GetImageByName("Pet.img");pets.ParseImage();int count=0;
foreach(var entry in JsonDocument.Parse(File.ReadAllText(".ioc-pass/ioc-catalog.json")).RootElement.EnumerateArray()){
 string id=entry.GetProperty("id").GetInt32().ToString(),kind=entry.GetProperty("kind").GetString()!,name=entry.GetProperty("name").GetString()!;
 IPropertyContainer parent=kind=="pets"?pets:(IPropertyContainer)eqp["Eqp"][kind=="hats"?"Cap":"Weapon"];
 var property=parent.WzProperties.FirstOrDefault(p=>p.Name==id);
 if(property==null){var added=new WzSubProperty(id);added.AddProperty(new WzStringProperty("name",name));parent.AddProperty(added);if(kind=="pets")pets.Changed=true;else eqp.Changed=true;count++;}
 else if(property["name"]==null){((IPropertyContainer)property).AddProperty(new WzStringProperty("name",name));if(kind=="pets")pets.Changed=true;else eqp.Changed=true;count++;}
}
foreach(var image in new[]{eqp,pets})new WzClassicXmlSerializer(2,LineBreak.Unix,false).SerializeImage(image,".ioc-pass/server-wz/String.wz/"+image.Name+".xml");
wz.SaveToDisk(path+".next",false,enc);wz.Dispose();File.Move(path+".next",path,true);Console.WriteLine($"Added {count} missing names for already-installed catalog assets.");
