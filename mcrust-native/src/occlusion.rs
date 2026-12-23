//! Face connectivity for a 16×16×16 section. Bit positions are x | (z << 4) | (y << 8).

const SIDE: usize = 16;
const VOLUME: usize = SIDE * SIDE * SIDE;
const ALL_VISIBLE: u64 = (1 << 36) - 1;

fn enqueue(index: usize, visited: &mut [u64; 64], stack: &mut [u16; VOLUME], len: &mut usize) {
    let word = &mut visited[index >> 6];
    let bit = 1u64 << (index & 63);
    if *word & bit == 0 {
        *word |= bit;
        stack[*len] = index as u16;
        *len += 1;
    }
}

/// Returns a 6×6 symmetric mask ordered down, up, north, south, west, east.
pub fn connected_faces(opaque: &[u64; 64]) -> u64 {
    let mut visited = *opaque;
    let mut stack = [0u16; VOLUME];
    let mut visibility = 0;
    for seed in 0..VOLUME {
        let x = seed & 15;
        let y = seed >> 8;
        let z = (seed >> 4) & 15;
        if x != 0 && x != 15 && y != 0 && y != 15 && z != 0 && z != 15 {
            continue;
        }

        let mut len = 0;
        let mut faces = 0u64;
        enqueue(seed, &mut visited, &mut stack, &mut len);
        while len != 0 {
            len -= 1;
            let index = stack[len] as usize;
            let x = index & 15;
            let y = index >> 8;
            let z = (index >> 4) & 15;
            for (coordinate, stride, negative_face) in [(y, 256, 0), (z, 16, 2), (x, 1, 4)] {
                if coordinate == 0 {
                    faces |= 1 << negative_face;
                } else {
                    enqueue(index - stride, &mut visited, &mut stack, &mut len);
                }
                if coordinate == 15 {
                    faces |= 1 << (negative_face + 1);
                } else {
                    enqueue(index + stride, &mut visited, &mut stack, &mut len);
                }
            }
        }
        for face in 0..6 {
            if faces & (1 << face) != 0 {
                visibility |= faces << (face * 6);
            }
        }
        if visibility == ALL_VISIBLE {
            break;
        }
    }
    visibility
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn solid_and_open_sections() {
        assert_eq!(connected_faces(&[0; 64]), ALL_VISIBLE);
        assert_eq!(connected_faces(&[u64::MAX; 64]), 0);
    }

    #[test]
    fn opaque_wall_separates_opposite_faces() {
        let repeated_x7 = 0x0080_0080_0080_0080;
        let mask = connected_faces(&[repeated_x7; 64]);
        assert_eq!(mask, ALL_VISIBLE & !(1 << (4 + 5 * 6)) & !(1 << (5 + 4 * 6)));
    }

    #[test]
    fn interior_air_pocket_never_reaches_a_face() {
        let mut blocked = [u64::MAX; 64];
        blocked[20] &= !(1 << 17);
        assert_eq!(connected_faces(&blocked), 0);
    }
}
