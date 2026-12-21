import { useEffect, useState } from 'react'

const escape = (s) => s.replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c])
const inline = (s) => escape(s).replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>').replace(/`(.+?)`/g, '<code>$1</code>')

/** Tiny Markdown renderer for our own legal documents (headings, lists, tables, paragraphs). */
function render(md) {
  const out = []
  let list = null
  let table = null
  const flush = () => {
    if (list) { out.push(`<${list.tag}>${list.items.map((i) => `<li>${inline(i)}</li>`).join('')}</${list.tag}>`); list = null }
    if (table) {
      const [head, , ...rows] = table
      const cells = (r) => r.split('|').slice(1, -1).map((c) => c.trim())
      out.push(`<table class="table"><thead><tr>${cells(head).map((c) => `<th>${inline(c)}</th>`).join('')}</tr></thead><tbody>${rows.map((r) => `<tr>${cells(r).map((c) => `<td>${inline(c)}</td>`).join('')}</tr>`).join('')}</tbody></table>`)
      table = null
    }
  }
  for (const line of md.split('\n')) {
    const h = line.match(/^(#{1,3}) (.*)/)
    const ul = line.match(/^- (.*)/)
    const ol = line.match(/^\d+\. (.*)/)
    if (line.startsWith('|')) { if (list) flush(); (table ||= []).push(line); continue }
    if (h) { flush(); out.push(`<h${h[1].length}>${inline(h[2])}</h${h[1].length}>`) }
    else if (ul || ol) {
      const tag = ul ? 'ul' : 'ol'
      if (table || (list && list.tag !== tag)) flush()
      ;(list ||= { tag, items: [] }).items.push((ul || ol)[1])
    } else if (!line.trim()) flush()
    else { flush(); out.push(`<p>${inline(line)}</p>`) }
  }
  flush()
  return out.join('\n')
}

export default function Legal({ doc }) {
  const [html, setHtml] = useState('')
  useEffect(() => { fetch(`/legal/${doc}.md`).then((r) => r.text()).then((t) => setHtml(render(t))) }, [doc])
  return <article className="card legal" dangerouslySetInnerHTML={{ __html: html }} />
}
