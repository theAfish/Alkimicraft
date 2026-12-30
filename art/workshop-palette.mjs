// Shared colour ramps for branch buildings, implements and the matter they hold.
// 0–5 are bark and worn faces. 6–8 are reserved for exposed ends and fibre.
export const branchwood = '292529 393133 493f3c 5e5048 746252 8c7761 a49170 bdab86 d4bf95'
export const loam = '493c35 55473e 635245 715f4e 806d58 93816c 69635c 8a8377'

const bark = branchwood.split(' ')
export const cord = [2, 4, 5, 6].map(i => bark[i]).join(' ')
export const flax = '766c60 958a77 ada28c c3b89f'
