import { createServer } from 'node:http'
import { randomInt } from 'node:crypto'
import express from 'express'
import { createProxyMiddleware } from 'http-proxy-middleware'
import { Server } from 'socket.io'

const api = process.env.API_TARGET || 'http://127.0.0.1:8080'
const app = express()
app.disable('x-powered-by')
app.use(createProxyMiddleware({ target: api, pathFilter: '/api', changeOrigin: true }))
app.use(express.static(import.meta.dirname + '/dist'))
app.get('/{*path}', (_, res) => res.sendFile(import.meta.dirname + '/dist/index.html'))
const server = createServer(app)
const io = new Server(server, { maxHttpBufferSize: 16384, serveClient: false })
async function get(socket, path) {
  const response = await fetch(api + '/api/' + path, {
    headers: { Authorization: 'Bearer ' + socket.handshake.auth.token },
    signal: AbortSignal.timeout(10000)
  })
  if (!response.ok) throw Error('Request denied')
  return response.json()
}
function shuffle(items) {
  for (let i = items.length - 1; i > 0; i--) {
    const j = randomInt(i + 1)
    ;[items[i],items[j]] = [items[j],items[i]]
  }
  return items
}
function quiz(cards) {
  const pool = [...new Set(cards.map(c => c.back).filter(Boolean))]
  if (pool.length < 2) return []
  return shuffle(cards.filter(c => c.front && c.back)).slice(0,20).map(c => ({
    question:c.front, correctAnswer:c.back,
    options:shuffle([c.back,...shuffle(pool.filter(a => a !== c.back)).slice(0,3)])
  }))
}

for (const exam of [false,true]) {
  const ns = io.of(exam ? '/exam-clone' : '/live-quiz')
  const rooms = new Map()
  ns.use(async (socket,next) => {
    try {
      socket.data.user = await get(socket,'users/me')
      if (!socket.data.user.id) throw Error()
      next()
    } catch { next(Error('Sign in again')) }
  })
  ns.on('connection', socket => {
    const {id,name} = socket.data.user
    let room, player, loading = false
    const fail = message => socket.emit('error',{message})
    function board(r) { return [...r.players.values()].sort((a,b) => b.score-a.score) }
    function info(r) { return {code:r.code,sessionId:r.code,hostId:r.hostId,players:board(r),status:r.state} }
    function update(r) {
      if (exam) ns.to(r.code).emit('leaderboard-update',{leaderboard:board(r)})
      else ns.to(r.code).emit('room:updated',info(r))
    }
    function finish(r) {
      if (!rooms.delete(r.code)) return
      clearTimeout(r.timer)
      clearTimeout(r.expiry)
      r.state = 'finished'
      const leaderboard = board(r)
      ns.to(r.code).emit(exam?'session-ended':'game:finished',{
        leaderboard,finalLeaderboard:leaderboard,totalQuestions:r.questions.length
      })
      ns.in(r.code).socketsLeave(r.code)
    }
    function enter(r,data,host) {
      room = r
      const nickname = String(data.nickname || data.name || name).trim().slice(0,40)
      player = {id,userId:id,name:nickname,nickname,score:0,correctCount:0,correctAnswers:0,answers:0,finished:false}
      r.players.set(id,player)
      socket.join(r.code)
      socket.emit(exam ? (host?'session-created':'joined-session') : (host?'room:created':'room:joined'),info(r))
      update(r)
    }
    socket.on(exam?'create-session':'create-room',async data => {
      const key = exam ? data?.examCloneId : data?.studySetId
      if (loading || (room && room.state !== 'finished') || !/^[a-f0-9-]{36}$/i.test(key)) return fail('Invalid room request')
      loading = true
      try {
        const questions = exam ? (await get(socket,'exam-clones/'+key+'/questions')).slice(0,10)
          : quiz(await get(socket,'study-sets/'+key+'/flashcards'))
        if (!questions.length) return fail(exam?'Add exam questions first':'Use cards with at least two different answers')
        if (!socket.connected) return
        let code
        do { code = String(randomInt(100000,1000000)) } while (rooms.has(code))
        const r = {code,questions,hostId:id,players:new Map(),state:'lobby',index:0}
        rooms.set(code,r)
        r.expiry = setTimeout(()=>finish(r),3600000)
        enter(r,data,true)
      } catch { fail('Unable to load your questions') }
      finally { loading = false }
    })
    socket.on(exam?'join-session':'join-room',data => {
      const r = rooms.get(data?.code)
      if (loading || (room && room.state !== 'finished') || r?.state !== 'lobby' || r.players.has(id) || r.players.size >= 50)
        return fail('Room unavailable or already joined')
      enter(r,data,false)
    })
    function ask(r) {
      if (r.index >= r.questions.length) return finish(r)
      r.state = 'playing'
      r.responses = new Map()
      const {question,options} = r.questions[r.index]
      ns.to(r.code).emit('question:start',{index:r.index,question,options,total:r.questions.length,timeLimit:20})
      r.timer = setTimeout(()=>reveal(r),20000)
    }
    function reveal(r) {
      clearTimeout(r.timer)
      r.state = 'result'
      const {question,options,correctAnswer} = r.questions[r.index]
      ns.to(r.code).emit('question:result',{questionIndex:r.index++,question,correctAnswer,
        correctIndex:options.indexOf(correctAnswer),playerAnswers:[...r.responses.values()],leaderboard:board(r)})
      r.timer = setTimeout(()=>ask(r),3000)
    }
    socket.on(exam?'start-session':'start-game',data => {
      const r = room
      if (!r || r.hostId !== id || r.state !== 'lobby' || r.code !== data?.code) return fail('Only the host can start the lobby')
      if (exam) {
        r.state = 'playing'
        ns.to(r.code).emit('session-started',{questions:r.questions.map(({id,question,options})=>({id,question,options}))})
      } else {
        r.state = 'countdown'
        ns.to(r.code).emit('game:countdown',{countdown:3})
        r.timer = setTimeout(()=>ask(r),3000)
      }
    })
    socket.on('submit-answer',data => {
      const r = room
      if (r?.state !== 'playing' || r.code !== data?.code) return
      const q = r.questions[exam ? player.answers : r.index]
      if (!q) return
      if (exam ? q.id !== data.questionId : (data.questionIndex !== r.index || r.responses.has(id) || !Number.isInteger(data.answerIndex))) return
      const answer = exam ? String(data.answer ?? '') : q.options[data.answerIndex]
      const correct = !!answer && answer.trim().toLowerCase() === q.correctAnswer?.trim().toLowerCase()
      player.answers++
      if (correct) {
        player.score += 100
        player.correctCount++
        player.correctAnswers++
      }
      if (exam) {
        socket.emit('graded',{correct,correctAnswer:q.correctAnswer,score:player.score})
        player.finished = player.answers === r.questions.length
        update(r)
        if (board(r).every(p=>p.finished)) r.timer = setTimeout(()=>finish(r),2200)
      } else {
        r.responses.set(id,{playerId:id,playerName:player.name,answerIndex:data.answerIndex,
          answerText:answer||'',correct,pointsEarned:correct?100:0})
        socket.emit('answer:locked',{questionIndex:r.index,answerIndex:data.answerIndex})
        ns.to(r.code).emit('answers:update',{answeredCount:r.responses.size,totalPlayers:r.players.size})
        if (r.responses.size === r.players.size) reveal(r)
      }
    })
    if (exam) {
      socket.on('end-session',()=>{ if (room?.hostId === id) finish(room) })
      socket.on('chat-message',data=>{
        if (room && room.state !== 'finished' && typeof data?.message === 'string')
          ns.to(room.code).emit('chat-message',{userId:id,nickname:player.nickname,message:data.message.slice(0,500),timestamp:new Date()})
      })
    }
    function leave() {
      const r = room
      if (!r) return
      room = null
      socket.leave(r.code)
      if (r.state === 'finished') return
      if (r.hostId === id && !player.finished) return finish(r)
      if (!player.finished) r.players.delete(id)
      update(r)
      if (board(r).every(p=>p.finished)) finish(r)
    }
    socket.on('leave-room',()=>{leave(); socket.emit('room:left')})
    socket.on('disconnect',leave)
  })
}
server.listen(Number(process.env.PORT || 8090),process.env.HOST || '127.0.0.1')
