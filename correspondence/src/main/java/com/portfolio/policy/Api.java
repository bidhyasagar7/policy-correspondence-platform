package com.portfolio.policy;
import java.util.*;import java.util.concurrent.TimeUnit;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.kafka.core.KafkaTemplate;import org.springframework.kafka.annotation.KafkaListener;import org.springframework.scheduling.annotation.Scheduled;import org.springframework.transaction.annotation.Transactional;import org.springframework.web.bind.annotation.*;import org.springframework.web.server.ResponseStatusException;import org.springframework.http.HttpStatus;import org.springframework.security.core.Authentication;
@RestController @RequestMapping("/api/letters") public class Api {
 final JdbcTemplate db;final KafkaTemplate<String,String> kafka;final ObjectMapper json;
 Api(JdbcTemplate db,KafkaTemplate<String,String> kafka,ObjectMapper json){this.db=db;this.kafka=kafka;this.json=json;}
 record Draft(String policyNumber,String recipient,String body){}
 @GetMapping public Object list(){return db.queryForList("select * from letters order by id");}
 @GetMapping("/{id}/audit") public Object audit(@PathVariable UUID id){return db.queryForList("select * from audit where letter_id=? order by id",id);}
 @PostMapping @Transactional public Object create(@RequestBody Draft d,Authentication a){if(d.policyNumber()==null||d.recipient()==null||d.body()==null||d.policyNumber().isBlank()||d.recipient().isBlank()||d.body().isBlank()||d.body().length()>4000||d.recipient().length()>100||d.policyNumber().length()>100)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);UUID id=UUID.randomUUID();db.update("insert into letters(id,policy_number,recipient,body,status,creator) values(?,?,?,?,?,?)",id,d.policyNumber(),d.recipient(),d.body(),"DRAFT",a.getName());log(id,a.getName(),"CREATE");return Map.of("id",id);}
 @PostMapping("/{id}/submit") @Transactional public void submit(@PathVariable UUID id,Authentication a){if(db.update("update letters set status='SUBMITTED' where id=? and status='DRAFT' and creator=?",id,a.getName())!=1)conflict();log(id,a.getName(),"SUBMIT");}
 @PostMapping("/{id}/approve") @Transactional public void approve(@PathVariable UUID id,Authentication a)throws Exception{if(db.update("update letters set status='APPROVED' where id=? and status='SUBMITTED' and creator<>?",id,a.getName())!=1)conflict();var row=db.queryForMap("select id,policy_number,recipient,body from letters where id=?",id);db.update("insert into outbox(id,payload) values(?,?)",UUID.randomUUID(),json.writeValueAsString(row));log(id,a.getName(),"APPROVE");}
 void conflict(){throw new ResponseStatusException(HttpStatus.CONFLICT,"Invalid transition or separation of duties");}
 void log(UUID id,String actor,String action){db.update("insert into audit(letter_id,actor,action) values(?,?,?)",id,actor,action);}
 @Scheduled(fixedDelay=2000) public void publish()throws Exception{for(var row:db.queryForList("select * from outbox where published=false limit 20")){kafka.send("letter-approved",row.get("id").toString(),row.get("payload").toString()).get(10,TimeUnit.SECONDS);db.update("update outbox set published=true where id=?",row.get("id"));}}
 @KafkaListener(topics="document-ready") @Transactional public void ready(String payload)throws Exception{var e=json.readTree(payload);UUID id=UUID.fromString(e.get("id").asText());if(db.update("update letters set status='GENERATED',object_key=? where id=? and status='APPROVED'",e.get("key").asText(),id)==1)log(id,"document-service","GENERATED");}
}
