import {
  GraduationCap,
  Code2,
  Database,
  Braces,
  Workflow,
  BookOpen,
} from 'lucide-react'
export function Brand() {
  return (
    <span className="brand">
      <i>
        <GraduationCap size={23} />
      </i>
      TutorSlot<span>.</span>
    </span>
  )
}
const themes = {
  Java: ['sage', Code2, '{ }'],
  SQL: ['lilac', Database, 'SQL'],
  React: ['blue', Braces, '⚛'],
  Algorithms: ['peach', Workflow, 'ƒ(x)'],
}
const theme = (t) => themes[t] || ['blue', BookOpen, 'Aa']
export function Tile({ topic }) {
  const [color, Icon] = theme(topic)
  return (
    <span className={'tile ' + color}>
      <Icon size={22} />
    </span>
  )
}
export function Art({ topic = 'Java' }) {
  const [color, , symbol] = theme(topic)
  return (
    <div className={'art ' + color} aria-hidden="true">
      <div className="art-grid" />
      <i className="paper back" />
      <i className="paper mid" />
      <div className="paper top">
        <span>• • •</span>
        <b>{symbol}</b>
        <i />
      </div>
      <b className="star">✳</b>
    </div>
  )
}
