const COMPOUND_STYLES: Record<string, { background: string; color: string }> = {
  SOFT: { background: '#ff3b3b', color: '#ffffff' },
  MEDIUM: { background: '#ffd23f', color: '#1a1a1a' },
  HARD: { background: '#f2f2f2', color: '#1a1a1a' },
  INTERMEDIATE: { background: '#3ddc84', color: '#0b1a10' },
  WET: { background: '#4aa3ff', color: '#06121f' },
}

const UNKNOWN_STYLE = { background: '#4b5563', color: '#ffffff' }

export function compoundStyle(compound: string | null) {
  return (compound && COMPOUND_STYLES[compound]) || UNKNOWN_STYLE
}