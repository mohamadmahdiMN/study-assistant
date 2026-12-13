// Run only against an isolated local database. Exam creation uses AI quota.
import assert from 'node:assert/strict'
import { randomUUID } from 'node:crypto'
import { io } from 'socket.io-client'
const origin = 'http://127.0.0.1:' + (process.env.PORT || 8090)
async function api(path,token,body,method = 'POST') {
  const res = await fetch(origin+'/api/'+path,{method,headers:{'Content-Type':'application/json',Authorization:'Bearer '+token},body:JSON.stringify(body)})
  assert.ok(res.ok,path+' returned '+res.status)
  return method==='DELETE' ? null : res.json()
}
const sockets = []
function receive(socket,event) {
  return new Promise((resolve,reject)=>{
    const timeout=setTimeout(()=>reject(new Error('Timeout waiting for '+event)),12000)
    socket.once(event,data=>{clearTimeout(timeout);resolve(data)})
  })
}
async function connect(namespace,token) {
  const socket=io(origin+'/'+namespace,{auth:{token},transports:['websocket'],forceNew:true,reconnection:false})
  sockets.push(socket)
  await receive(socket,token?'connect':'connect_error')
  return socket
}
const accounts=[]
try {
  for (const name of ['Host','Guest']) accounts.push(await api('auth/register','',{name,email:randomUUID()+'@example.test',password:randomUUID()}))
  const [a,b]=accounts
  const set=await api('study-sets',a.token,{title:'Arithmetic',isPublic:false})
  for (const x of [1,2]) await api('study-sets/'+set.id+'/flashcards',a.token,{front:x+'+1',back:String(x+1)})
  await connect('live-quiz','')
  const host=await connect('live-quiz',a.token)
  const guest=await connect('live-quiz',b.token)
  guest.emit('create-room',{studySetId:set.id})
  await receive(guest,'error')
  host.emit('create-room',{studySetId:set.id})
  const {code}=await receive(host,'room:created')
  guest.emit('join-room',{code,name:'Guest'})
  assert.equal((await receive(guest,'room:joined')).players.length,2)
  guest.emit('start-game',{code})
  await receive(guest,'error')
  host.emit('start-game',{code})
  for (let index=0;index<2;index++) {
    const q=await receive(guest,'question:start')
    const answerIndex=q.options.indexOf(String(Number(q.question[0])+1))
    host.emit('submit-answer',{code,questionIndex:index,answerIndex})
    host.emit('submit-answer',{code,questionIndex:index,answerIndex})
    guest.emit('submit-answer',{code,questionIndex:index,answerIndex:1-answerIndex})
    const result=await receive(guest,'question:result')
    assert.equal(result.playerAnswers.length,2)
  }
  assert.deepEqual((await receive(guest,'game:finished')).leaderboard.map(p=>p.score),[200,0])
  console.log('Live quiz passed')
  const exam=await api('exam-clones',a.token,{title:'Math test',originalText:'What is 2 + 2? Correct answer: 4.',questionCount:2})
  const answers=await api('exam-clones/'+exam.id+'/questions',a.token,undefined,'GET')
  const teacher=await connect('exam-clone',a.token)
  const student=await connect('exam-clone',b.token)
  teacher.emit('create-session',{examCloneId:exam.id})
  const room=await receive(teacher,'session-created')
  student.emit('join-session',{code:room.code,nickname:'Student'})
  await receive(student,'joined-session')
  student.emit('chat-message',{code:room.code,message:'Ready'})
  assert.equal((await receive(teacher,'chat-message')).message,'Ready')
  teacher.emit('start-session',{code:room.code})
  const {questions}=await receive(student,'session-started')
  for (const q of questions) {
    assert.equal(q.correctAnswer,undefined)
    teacher.emit('submit-answer',{code:room.code,questionId:q.id,answer:answers.find(a=>a.id===q.id).correctAnswer})
    student.emit('submit-answer',{code:room.code,questionId:q.id,answer:'wrong',isCorrect:true})
    assert.equal((await receive(student,'graded')).correct,false)
  }
  assert.deepEqual((await receive(student,'session-ended')).finalLeaderboard.map(p=>p.score),[100*questions.length,0])
  console.log('Collaborative exam passed')
} finally {
  sockets.forEach(s=>s.disconnect())
  for(const a of accounts) await api('users/me',a.token,undefined,'DELETE')
}
