// Isolated fixtures for the local rehearsal only. Never accept external endpoints.
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
if (!process.argv.includes('--local-test-only')) throw Error('Specify --local-test-only');
process.env.FIRESTORE_EMULATOR_HOST = '127.0.0.1:8080';
process.env.FIREBASE_AUTH_EMULATOR_HOST = '127.0.0.1:9099';
const { initializeApp } = require('firebase-admin/app');
const { getAuth } = require('firebase-admin/auth');
const { getFirestore, Timestamp } = require('firebase-admin/firestore');
const app = initializeApp({projectId:'umfloodwatch-5b713'});
const db = getFirestore(app), auth = getAuth(app);
const label = 'TEST ONLY – Simulated incident';
const accounts = ['student1','student2','staff','visitor'].map((name,i)=>({
  uid:'test-only-phase12-'+name, displayName:'TEST ONLY '+name,
  email:'phase12.'+name+'@'+['siswa.um.edu.my','siswa.um.edu.my','um.edu.my','example.invalid'][i],
  emailVerified:true
}));
const scenarios = [['gate-kl','CAUTION','UNSAFE'],['gate-pj','SAFE','CAUTION'],['gate-damansara','CAUTION','SAFE']];
async function seed(){
  const existing = await auth.listUsers();
  if(existing.pageToken || existing.users.some(u=>!accounts.some(a=>a.uid===u.uid && a.email===u.email)))
    throw Error('Non-demo accounts present. Use a separate rehearsal snapshot.');
  const zones = await db.collection('campus_zones').get();
  if(zones.size!==18 || zones.docs.some(z=>z.get('vehicleStatus')!=='UNKNOWN'||z.get('pedestrianStatus')!=='UNKNOWN'))
    throw Error('Requires 18 reference zones with UNKNOWN status');
  for(const name of ['users','flood_reports','public_reports','alerts']){
    const docs=await db.collection(name).get();
    if(docs.docs.some(d=>name==='users' ? !accounts.some(a=>a.uid===d.id && d.get('name')===a.displayName)
      : !['gate-kl','faculty-fsktm'].some(id=>d.id===(name==='alerts'?'report_':'')+'test-only-phase12-'+id) || !d.get('isSyntheticDemo')))
      throw Error('Non-fixture data in '+name+'. Refusing to mix scenarios.');
  }
  const file=path.join(__dirname,'data','phase12-password.txt');
  if(!fs.existsSync(file)){
    if(existing.users.length) throw Error('Retain original local login file');
    fs.writeFileSync(file,crypto.randomBytes(9).toString('hex'),{flag:'wx'});
  }
  const password=fs.readFileSync(file,'utf8').trim();
  const batch=db.batch(), now=Timestamp.now(), expiresAt=Timestamp.fromMillis(Date.now()+7200000);
  for(const [i,a] of accounts.entries()){
    if(!existing.users.some(u=>u.uid===a.uid)) await auth.createUser({...a,password});
    const ref=db.doc('users/'+a.uid);
    if(!(await ref.get()).exists) batch.create(ref,{name:a.displayName,role:['STUDENT','STUDENT','STAFF','VISITOR'][i],
      commuteMode:i===1?'DRIVING':'WALKING',subscribedZoneIds:['gate-kl','faculty-fsktm'],createdAt:now});
  }
  for(const [id,walk,drive] of scenarios){
    const zone=zones.docs.find(z=>z.id===id);
    if(zone.get('testOnlyRoute') && zone.get('testOnlyRoute.label')!=='TEST ONLY') throw Error('Unexpected overlay');
    batch.update(zone.ref,{testOnlyRoute:{label:'TEST ONLY',walk,drive,updatedAt:now,expiresAt}},{lastUpdateTime:zone.updateTime});
  }
  for(const [i,zoneId] of ['gate-kl','faculty-fsktm'].entries()){
    const id='test-only-phase12-'+zoneId, ref=db.doc('flood_reports/'+id);
    const owner=accounts[i].uid, voter=accounts[1-i].uid;
    const votes=await ref.collection('votes').get();
    const voteType=i?'CLEARED':'CONFIRM';
    if(votes.empty) batch.create(ref.collection('votes').doc(voter),{voteType,createdAt:now});
    const types=votes.empty?[voteType]:votes.docs.map(v=>v.get('voteType'));
    const common={zoneId,incidentType:'FLOOD',reportedSeverity:i?'LOW':'HIGH',createdAt:now,
      status:'ACTIVE',isSyntheticDemo:true,syntheticLabel:label};
    const communityStatus=require('./community-policy.cjs').communityStatusForVotes(
      types.filter(t=>t==='CONFIRM').length,types.filter(t=>t==='CLEARED').length);
    batch.set(ref,{...common,userId:owner,description:label,verificationStatus:'PENDING',updatedAt:now,
      location:zones.docs.find(z=>z.id===zoneId).get('location'),photoPath:null,estimatedWaterLevelCm:null},{merge:true});
    batch.set(db.doc('public_reports/'+id),{...common,publicationMode:'SYNTHETIC_DEMO',publicationStatus:'PUBLISHED',
      communityStatus,confirmCount:types.filter(t=>t==='CONFIRM').length,clearedCount:types.filter(t=>t==='CLEARED').length,votesUpdatedAt:now},{merge:true});
    batch.set(db.doc('alerts/report_'+id),{zoneId,reportId:id,title:label,message:label+' · '+zoneId,
      isActive:true,sourceType:'COMMUNITY_ADVISORY',severity:common.reportedSeverity,createdAt:now,expiresAt,
      communityStatus,isSyntheticDemo:true,syntheticLabel:label},{merge:true});
  }
  await batch.commit();
  console.log('TEST ONLY rehearsal ready. Local login file:',file);
}
seed().catch(e=>{console.error(e.message);process.exitCode=1}).finally(()=>db.terminate());
