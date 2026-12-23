import MenuScreenPrototype from './prototype/MenuScreenPrototype'
import SetupScreenPrototype from './prototype/SetupScreenPrototype'

export default function App() {
  return new URLSearchParams(location.search).get('screen') === 'setup' ? <SetupScreenPrototype /> : <MenuScreenPrototype />
}
