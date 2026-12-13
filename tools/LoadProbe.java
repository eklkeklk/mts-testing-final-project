import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Короткий закрытый профиль: до 200 запросов, 1–4 пользователя, пауза 100 мс, лимит 30 с. */
class LoadProbe {
    record Sample(int id,int status,double millis) { }
    public static void main(String[] args) throws Exception {
        if(args.length==0)throw new IllegalArgumentException("java tools/LoadProbe.java http://127.0.0.1:8080 [100] [2]");
        URI base=URI.create(args[0]);
        if(!base.getScheme().equals("http")||!Set.of("127.0.0.1","localhost","[::1]","::1").contains(base.getHost())||base.getUserInfo()!=null||base.getQuery()!=null||!(base.getPath().isEmpty()||base.getPath().equals("/")))throw new IllegalArgumentException("Разрешён только локальный учебный HTTP-стенд");
        int total=args.length>1?Integer.parseInt(args[1]):100,threads=args.length>2?Integer.parseInt(args[2]):2;
        if(total<10||total>200||threads<1||threads>4)throw new IllegalArgumentException("Запросы 10..200, пользователи 1..4");
        Path out=Path.of("artifacts","load_"+Instant.now().toEpochMilli());Files.createDirectories(out);
        List<Sample> samples=Collections.synchronizedList(new ArrayList<>());AtomicInteger sequence=new AtomicInteger();
        try(HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).followRedirects(HttpClient.Redirect.NEVER).build()) {
            HttpRequest request=HttpRequest.newBuilder(base.resolve("/api/orders")).timeout(Duration.ofSeconds(3)).header("Authorization","Bearer student-alice").GET().build();
            for(int i=0;i<5;i++){if(client.send(request,HttpResponse.BodyHandlers.discarding()).statusCode()!=200)throw new IllegalStateException("Прогрев не прошёл");}
            long start=System.nanoTime(),deadline=start+TimeUnit.SECONDS.toNanos(30);
            try(ExecutorService pool=Executors.newFixedThreadPool(threads)) {
                List<Future<?>> tasks=new ArrayList<>();
                for(int i=0;i<threads;i++)tasks.add(pool.submit(()->{
                    while(System.nanoTime()<deadline){int id=sequence.incrementAndGet();if(id>total)break;long before=System.nanoTime();int status=0;
                        try{status=client.send(request,HttpResponse.BodyHandlers.discarding()).statusCode();}catch(Exception ignored){}
                        samples.add(new Sample(id,status,(System.nanoTime()-before)/1e6));
                        try{Thread.sleep(100);}catch(InterruptedException ex){Thread.currentThread().interrupt();break;}
                    }
                }));for(Future<?> task:tasks)task.get();
            }
            double elapsed=(System.nanoTime()-start)/1e9;List<Double> latency=samples.stream().map(Sample::millis).sorted().toList();
            int errors=(int)samples.stream().filter(s->s.status()!=200).count();
            double p95=latency.isEmpty()?Double.NaN:latency.get((int)Math.ceil(latency.size()*.95)-1);
            StringBuilder csv=new StringBuilder("request,status,milliseconds\n");samples.stream().sorted(Comparator.comparingInt(Sample::id)).forEach(s->csv.append(String.format(Locale.ROOT,"%d,%d,%.3f%n",s.id(),s.status(),s.millis())));Files.writeString(out.resolve("requests.csv"),csv);
            String result=String.format(Locale.ROOT,"requests=%d%nerrors=%d%nerror_rate=%.5f%nseconds=%.3f%nrps=%.3f%np95_all_ms=%.3f%nusers=%d%npacing_ms=100%nwarmup_excluded=5%ntimeout_seconds=3%n",samples.size(),errors,samples.isEmpty()?Double.NaN:(double)errors/samples.size(),elapsed,samples.size()/elapsed,p95,threads);
            Files.writeString(out.resolve("summary.properties"),result);System.out.println(out.toAbsolutePath()+"\n"+result);
            if(samples.isEmpty()||errors>0)System.exit(1);
        }
    }
}
