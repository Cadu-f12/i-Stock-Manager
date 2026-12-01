import CategoryReport from './CategoryReport'
import PastilleReport from './PastilleReport'
import './Reports.css'

export default function Reports() {
  return <>
    <CategoryReport />
    <details className="report-card chart-panel" open>
      <summary><h2>Entradas e saídas por mês</h2></summary>
      <PastilleReport>{null}</PastilleReport>
    </details>
  </>
}
