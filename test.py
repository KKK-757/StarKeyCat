import pathlib,subprocess as sp,os
os.chdir(pathlib.Path(__file__).resolve().parent)
j=pathlib.Path(os.environ.get("JAVA_HOME","C:/Program Files/Java/jdk-25.0.4.1"))/"bin"
sp.run([j/'javac.exe','-encoding','UTF-8','-d','build/test','src/Config.java','src/PortRetry.java','tests/ConfigTest.java','tests/CommandsTest.java','src/Commands.java','src/ChangeCheck.java','src/Choices.java','tests/SharedPreferences.java','tests/ChoicesTest.java','src/PairInput.java','src/Reply.java','tests/RegressionTest.java','tests/ReleaseTest.java','tests/AuditTest.java','tests/AvailabilityTest.java','tests/MatrixTest.java','tests/TransportTest.java','tests/Context.java','tests/SystemClock.java','tests/NsdManager.java','tests/NsdServiceInfo.java','src/Discovery.java','src/Picker.java',*sorted(pathlib.Path('tests/ui').glob('*.java'))],check=True)
sp.run([j/'java.exe','-cp','build/test','local.passkey.switcher.ConfigTest'],check=True)

sp.run([j/'java.exe','-cp','build/test','local.passkey.switcher.CommandsTest'],check=True)

sp.run([j/'java.exe','-cp','build/test','local.passkey.switcher.ChoicesTest'],check=True)

sp.run([j/'java.exe','-cp','build/test','local.passkey.switcher.RegressionTest'],check=True)

sp.run([j/'java.exe','-cp','build/test','local.passkey.switcher.ReleaseTest'],check=True)

sp.run([j/'java.exe','-cp','build/test','local.passkey.switcher.AuditTest'],check=True)

sp.run([j/'java.exe','-cp','build/test','local.passkey.switcher.MatrixTest'],check=True)

sp.run([j/'java.exe','-cp','build/test','local.passkey.switcher.TransportTest'],check=True)

sp.run([j/'java.exe','-cp','build/test','local.passkey.switcher.PickerTest'],check=True)

sp.run([j/'java.exe','-cp','build/test','local.passkey.switcher.AvailabilityTest'],check=True)
