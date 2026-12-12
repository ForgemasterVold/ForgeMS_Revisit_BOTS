# Asset preparation and regression sources

These are the generators, catalog inputs, and regression probes used for this release. They preserve the development workspace paths from the tested build. Adjust the client/stage roots and MapleLib project reference for another checkout before running them.

Requirements: Java 21, Mockito/Byte Buddy for Java probes, .NET 10 Windows, MapleLib, the current v83 client WZ files, and the donor assets described by asset-plan.json. The download script obtains the GMS v200 donor inputs. Run class labels, import/normalization, original stats extension, Vicious override, catalog repairs and final asset validation against an isolated stage. The first-rebirth model is a calculation rather than an authenticated farming test.
