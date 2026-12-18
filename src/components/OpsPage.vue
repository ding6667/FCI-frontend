<script lang="ts">
import { defineComponent, h, type PropType } from 'vue'

export interface OpsStat {
  label: string
  value: unknown
  unit?: string
  tone?: 'green' | 'warn' | 'red'
}

export const OpsPage = defineComponent({
  name: 'OpsPage',
  props: {
    eyebrow: { type: String, required: true },
    title: { type: String, required: true },
    description: { type: String, required: true },
    date: { default: undefined },
    actions: { default: undefined },
    stats: { type: Array as PropType<OpsStat[]>, default: undefined },
    side: { default: undefined },
    equal: { type: Boolean, default: false },
  },
  setup(props, { slots }) {
    return () => {
      const date = slots.date ? slots.date() : props.date
      const actions = slots.actions ? slots.actions() : props.actions
      const side = slots.side ? slots.side() : props.side

      return h('section', { class: 'page active' }, [
        h('div', { class: 'page-head' }, [
          h('div', null, [
            h('p', { class: 'eyebrow' }, props.eyebrow),
            h('h1', { class: 'page-title' }, props.title),
            h('p', { class: 'page-desc' }, props.description),
          ]),
          h('div', { class: 'page-actions' }, [
            date ? h('div', { class: 'page-date' }, date) : null,
            actions,
          ]),
        ]),

        props.stats && props.stats.length
          ? h(
              'div',
              { class: 'ops-stat-grid' },
              props.stats.map((stat) =>
                h('div', { class: `ops-stat ${stat.tone ?? ''}`, key: stat.label }, [
                  h('span', null, stat.label),
                  h('b', null, [stat.value as any, stat.unit ? h('small', null, stat.unit) : null]),
                ]),
              ),
            )
          : null,

        h('div', { class: `ops-grid ${props.equal ? 'equal' : ''}` }, [
          h('div', null, slots.default ? slots.default() : null),
          side ? h('aside', { class: 'side-stack' }, side) : null,
        ]),
      ])
    }
  },
})

export default OpsPage

export const Timeline = defineComponent({
  name: 'Timeline',
  props: {
    items: {
      type: Array as PropType<{ title: string; sub: string; pending?: boolean }[]>,
      required: true,
    },
  },
  setup(props) {
    return () =>
      h(
        'div',
        { class: 'timeline' },
        props.items.map((item, index) =>
          h('div', { class: `timeline-item ${item.pending ? 'pending' : ''}`, key: `${item.title}-${index}` }, [
            h('b', null, item.title),
            h('span', null, item.sub),
          ]),
        ),
      )
  },
})
</script>