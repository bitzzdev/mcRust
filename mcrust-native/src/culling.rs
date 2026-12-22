use crate::math::{Vec3, AABB};

#[derive(Debug, Clone, Copy)]
#[repr(C)]
pub struct FrustumPlane {
    pub normal: Vec3,
    pub distance: f32,
}

impl FrustumPlane {
    pub const fn new(nx: f32, ny: f32, nz: f32, distance: f32) -> Self {
        Self {
            normal: Vec3::new(nx, ny, nz),
            distance,
        }
    }

    #[inline(always)]
    pub fn distance_to_point(&self, point: Vec3) -> f32 {
        self.normal.dot(point) + self.distance
    }

    #[inline(always)]
    pub fn is_outside_aabb(&self, aabb: &AABB) -> bool {
        let px = if self.normal.x > 0.0 {
            aabb.max_x
        } else {
            aabb.min_x
        };
        let py = if self.normal.y > 0.0 {
            aabb.max_y
        } else {
            aabb.min_y
        };
        let pz = if self.normal.z > 0.0 {
            aabb.max_z
        } else {
            aabb.min_z
        };

        self.normal.x * px + self.normal.y * py + self.normal.z * pz + self.distance < 0.0
    }
}

#[inline]
pub fn cull_aabb_batch(
    planes: &[FrustumPlane; 6],
    boxes: &[AABB],
    visibility_out: &mut [u8],
) -> usize {
    let mut visible_count = 0;

    for (chunk, output) in boxes.chunks(8).zip(visibility_out.iter_mut()) {
        let mut mask = 0u8;
        for (bit, aabb) in chunk.iter().enumerate() {
            if !planes.iter().any(|plane| plane.is_outside_aabb(aabb)) {
                mask |= 1 << bit;
            }
        }

        // Preserve bits outside the input range in a partial final byte.
        let written = ((1u16 << chunk.len()) - 1) as u8;
        *output = (*output & !written) | mask;
        visible_count += mask.count_ones() as usize;
    }

    visible_count
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_cull_aabb_batch() {
        let planes = [
            FrustumPlane::new(1.0, 0.0, 0.0, 10.0),
            FrustumPlane::new(-1.0, 0.0, 0.0, 10.0),
            FrustumPlane::new(0.0, 1.0, 0.0, 10.0),
            FrustumPlane::new(0.0, -1.0, 0.0, 10.0),
            FrustumPlane::new(0.0, 0.0, 1.0, 10.0),
            FrustumPlane::new(0.0, 0.0, -1.0, 10.0),
        ];

        let boxes = [
            AABB::new(-1.0, -1.0, -1.0, 1.0, 1.0, 1.0),
            AABB::new(20.0, 20.0, 20.0, 22.0, 22.0, 22.0),
        ];

        let mut visibility = [0u8; 1];
        let visible = cull_aabb_batch(&planes, &boxes, &mut visibility);

        assert_eq!(visible, 1);
        assert_eq!(visibility[0] & 1, 1);
        assert_eq!((visibility[0] >> 1) & 1, 0);
    }
    #[test]
    fn writes_multiple_bitmap_bytes_and_preserves_unused_tail_bits() {
        let plane = FrustumPlane::new(1.0, 0.0, 0.0, 0.0);
        let inside = AABB::new(0.0, 0.0, 0.0, 1.0, 1.0, 1.0);
        let outside = AABB::new(-2.0, 0.0, 0.0, -1.0, 1.0, 1.0);
        let mut boxes = [inside; 10];
        boxes[1] = outside;
        boxes[8] = outside;
        let mut out = [0xff; 2];
        assert_eq!(cull_aabb_batch(&[plane; 6], &boxes, &mut out), 8);
        assert_eq!(out, [0xfd, 0xfe]);
    }

}
