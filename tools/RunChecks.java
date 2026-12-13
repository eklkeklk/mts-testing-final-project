import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.regex.*;
import javax.xml.parsers.*;
import org.w3c.dom.*;

/** Один и тот же сценарий локально и в GitLab. Зависимости: только JDK 21 и Maven. */
class RunChecks {
    static final Set<String> REQUIRED=Set.of("UT01","UT02","UT03","API01","API02","API03","DB01","DB02","UI01","UI02");
    static final Pattern ID=Pattern.compile("^(UT0[1-3]|API0[1-3]|DB0[12]|UI0[12])_");
    static Path artifact;
    public static void main(String[] args) throws Exception {
        String mode=args.length==0?"full":args[0];
        if(!Set.of("preflight","full","smoke","failure").contains(mode))throw new IllegalArgumentException("Режим: preflight | full | smoke | failure");
        artifact=Path.of("artifacts",mode+"_"+Instant.now().toEpochMilli());Files.createDirectories(artifact);
        System.out.println("Режим "+mode+". Логи: "+artifact.toAbsolutePath());
        List<String> test=new ArrayList<>(List.of("clean","test"));
        if(mode.equals("preflight"))test.add("-Ppreflight");
        if(mode.equals("smoke"))test.add("-Psmoke");
        if(mode.equals("failure"))test.add("-Ddemo.fail=true");
        long start=System.nanoTime();int maven=run(test,"maven.log");double seconds=(System.nanoTime()-start)/1e9;
        int tests=0,skipped=0,failed=0;Set<String> ids=new TreeSet<>();
        DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        f.setFeature("http://xml.org/sax/features/external-general-entities",false);
        f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);
        Path reports=Path.of("target/surefire-reports");
        if(Files.isDirectory(reports))try(var files=Files.list(reports)) {
            for(Path file:files.filter(p->p.getFileName().toString().startsWith("TEST-")&&p.toString().endsWith(".xml")).toList()) {
                NodeList cases=f.newDocumentBuilder().parse(file.toFile()).getElementsByTagName("testcase");
                for(int i=0;i<cases.getLength();i++) {
                    Element c=(Element)cases.item(i);tests++;
                    if(c.getElementsByTagName("skipped").getLength()>0)skipped++;
                    if(c.getElementsByTagName("failure").getLength()+c.getElementsByTagName("error").getLength()>0)failed++;
                    Matcher match=ID.matcher(c.getAttribute("name"));if(match.find())ids.add(match.group(1));
                }
            }
        }
        // Maven clean в этом запуске удаляет старые результаты перед тестами.
        Set<String> missing=new TreeSet<>(REQUIRED);missing.removeAll(ids);
        boolean gate=tests>0&&skipped==0&&failed==0;
        if(mode.equals("full")||mode.equals("failure"))gate=gate&&missing.isEmpty();
        if(mode.equals("smoke"))gate=gate&&ids.size()==3;
        int allure=run(List.of("allure:report"),"allure.log");
        for(String path:List.of("surefire-reports","allure-results","site/allure-maven-plugin"))copy(Path.of("target",path),artifact.resolve(path));
        int exit=maven!=0?maven:!gate?6:allure!=0?allure:0;
        String summary="mode="+mode+"\nexit="+exit+"\nmaven_exit="+maven+"\nallure_exit="+allure+"\ntests="+tests+"\npassed="+(tests-skipped-failed)+"\nskipped="+skipped+"\nfailed="+failed+"\nseconds="+String.format(Locale.ROOT,"%.3f",seconds)+"\nscenario_ids="+String.join(",",ids)+"\nmissing_ids="+String.join(",",missing)+"\n";
        Files.writeString(artifact.resolve("summary.properties"),summary);System.out.println(summary);
        if(mode.equals("preflight"))System.out.println("Preflight проверяет только среду. Он НЕ означает, что итоговая работа выполнена.");
        if(exit!=0)System.err.println("Проверка НЕ пройдена. При starter TODO и контролируемом падении это ожидается. Смотрите сохранённые логи.");
        System.exit(exit);
    }
    static int run(List<String> args,String log) throws Exception {
        List<String> command=new ArrayList<>();
        if(System.getProperty("os.name").startsWith("Windows"))command.addAll(List.of("cmd","/c","mvn.cmd"));else command.add("mvn");
        command.addAll(List.of("-B","-ntp"));String repo=System.getenv("WORKSHOP_MAVEN_REPO");
        if(repo!=null&&!repo.isBlank())command.add("-Dmaven.repo.local="+repo);
        command.addAll(args);
        Process p=new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(artifact.resolve(log).toFile()).start();
        if(!p.waitFor(15,java.util.concurrent.TimeUnit.MINUTES)){p.destroyForcibly();p.waitFor();return 124;}return p.exitValue();
    }
    static void copy(Path from,Path to) throws Exception {
        if(!Files.exists(from))return;
        try(var files=Files.walk(from)) {for(Path p:files.toList()){Path dst=to.resolve(from.relativize(p));if(Files.isDirectory(p))Files.createDirectories(dst);else{Files.createDirectories(dst.getParent());Files.copy(p,dst,StandardCopyOption.REPLACE_EXISTING);}}}
    }
}
